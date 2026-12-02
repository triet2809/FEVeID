package feveid.payment.email;

import com.jayway.jsonpath.JsonPath;
import feveid.account.enums.AccountRole;
import feveid.common.config.TimeConfig;
import feveid.notification.email.EmailSender;
import feveid.payment.repository.PaymentTransactionRepository;
import feveid.support.ApiTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Clock;
import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Email "đăng ký thành công" khi nhận được tiền (requirements.md 12.2, Bài 18.4).
// EmailSender là mock; email gửi trên luồng khác (@Async) nên dùng timeout(...) / after(...) như NotificationEmailTest
@TestPropertySource(properties = {
        "app.mail.enabled=true",
        "app.mail.base-url=https://fpteventclub.id.vn"
})
class PaymentConfirmationEmailTest extends ApiTestSupport {
    private static final String WEBHOOK = "/api/payments/sepay/webhook";
    private static final String KEY = "Apikey test-webhook-key";
    private static final String SUBJECT = "[FEVeID] Đăng ký thành công: Đêm nhạc";
    private static final long PRICE = 50_000;
    private static final long WAIT_MS = 5000;

    @MockitoBean
    private EmailSender emailSender;
    @MockitoBean
    private Clock clock;
    @Autowired
    private PaymentTransactionRepository paymentTransactionRepository;

    private String hrToken;
    private long eventId;
    private String anCode;

    @BeforeEach
    void setUp() throws Exception {
        cleanDatabase();
        createMember("hr@feveid.test", AccountRole.HR, "Le Thi HR");
        createMember("an@feveid.test", AccountRole.MEMBER, "Nguyen Van An");
        hrToken = tokenOf("hr@feveid.test");
        eventId = publishedPaidEvent();
        String body = asUser(post("/api/registrations"), "{\"eventId\": " + eventId + "}", tokenOf("an@feveid.test"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        anCode = JsonPath.read(body, "$.payment.paymentCode");
    }

    @Test
    void webhookMatched_emailsMember() throws Exception {
        webhook(1, PRICE, anCode);

        verify(emailSender, timeout(WAIT_MS)).send(eq("an@feveid.test"), eq(SUBJECT),
                contains("Thời gian: 08:00 ngày 05/12/2026"));
        verify(emailSender).send(eq("an@feveid.test"), eq(SUBJECT),
                contains("https://fpteventclub.id.vn/app/my-events"));
    }

    @Test
    void webhookOverpaid_emailMentionsRefund() throws Exception {
        webhook(1, 70_000, anCode);

        verify(emailSender, timeout(WAIT_MS)).send(eq("an@feveid.test"), eq(SUBJECT), contains("thừa 20.000 đ"));
    }

    @Test
    void guest_emailGoesToGuestAddress_withPublicEventLink() throws Exception {
        String body = mockMvc.perform(post("/api/public/events/" + eventId + "/registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName": "Le Khach", "email": "khach@gmail.com", "phone": "0912345678",
                                 "school": "FPTU"}
                                """))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String guestCode = JsonPath.read(body, "$.payment.paymentCode");

        webhook(1, PRICE, guestCode);

        verify(emailSender, timeout(WAIT_MS)).send(eq("khach@gmail.com"), eq(SUBJECT),
                contains("https://fpteventclub.id.vn/events/" + eventId));
    }

    @Test
    void notConfirmed_noEmail() throws Exception {
        webhook(1, 40_000, anCode);        // UNDERPAID
        webhook(2, PRICE, "khong co ma");  // NO_CODE

        verify(emailSender, after(1500).never()).send(anyString(), anyString(), anyString());
    }

    @Test
    void duplicateWebhook_oneEmailOnly() throws Exception {
        webhook(1, PRICE, anCode);
        webhook(1, PRICE, anCode);

        verify(emailSender, after(1500).times(1)).send(anyString(), anyString(), anyString());
    }

    @Test
    void manualConfirmOnReconciliationPage_emailsToo() throws Exception {
        webhook(1, PRICE, "NGUYEN VAN AN chuyen tien");
        long txId = paymentTransactionRepository.findAllByOrderByIdAsc().getFirst().getId();
        verify(emailSender, after(500).never()).send(anyString(), anyString(), anyString());

        asUser(post("/api/payments/transactions/" + txId + "/resolve"), """
                {"resolution": "CONFIRMED_REGISTRATION", "paymentCode": "%s", "note": "Xác nhận qua Zalo"}
                """.formatted(anCode), hrToken).andExpect(status().isOk());

        verify(emailSender, timeout(WAIT_MS)).send(eq("an@feveid.test"), eq(SUBJECT), anyString());
    }

    @Test
    void mailServerDown_webhookStillSucceeds() throws Exception {
        doThrow(new MailSendException("SMTP sập")).when(emailSender).send(anyString(), anyString(), anyString());

        mockMvc.perform(post(WEBHOOK).header("Authorization", KEY).contentType(MediaType.APPLICATION_JSON)
                        .content(payload(1, PRICE, anCode)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
        verify(emailSender, timeout(WAIT_MS)).send(eq("an@feveid.test"), anyString(), anyString());
    }

    // ---------- Hỗ trợ ----------

    private void webhook(long id, long amount, String content) throws Exception {
        mockMvc.perform(post(WEBHOOK).header("Authorization", KEY).contentType(MediaType.APPLICATION_JSON)
                        .content(payload(id, amount, content)))
                .andExpect(status().isOk());
    }

    private static String payload(long id, long amount, String content) {
        return """
                {"id": %d, "gateway": "MBBank", "transactionDate": "2026-11-26 10:05:00",
                 "accountNumber": "0123456789", "content": "%s", "transferType": "in",
                 "transferAmount": %d, "referenceCode": "FT2633012345"}
                """.formatted(id, content, amount);
    }

    private void setNow(String vnLocalDateTime) {
        when(clock.getZone()).thenReturn(TimeConfig.CLUB_ZONE);
        when(clock.instant()).thenReturn(
                LocalDateTime.parse(vnLocalDateTime).atZone(TimeConfig.CLUB_ZONE).toInstant());
    }

    private long publishedPaidEvent() throws Exception {
        setNow("2026-11-25T10:00");
        String body = asUser(post("/api/events"), """
                {"name": "Đêm nhạc", "visibility": "PUBLIC", "capacity": 100, "price": %d,
                 "registrationOpensAt": "2026-11-25T00:00:00+07:00",
                 "registrationClosesAt": "2026-12-04T23:59:00+07:00"}
                """.formatted(PRICE), hrToken)
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(body, "$.id")).longValue();
        asUser(put("/api/events/" + id + "/phases"), """
                {"phases": [
                  {"name": "Coming soon", "startsAt": "2026-12-01T00:00:00+07:00", "kind": "UPCOMING"},
                  {"name": "Check-in",    "startsAt": "2026-12-05T08:00:00+07:00", "kind": "ONGOING"},
                  {"name": "Done",        "startsAt": "2026-12-05T17:00:00+07:00", "kind": "COMPLETED"}
                ]}
                """, hrToken).andExpect(status().isOk());
        asUser(post("/api/events/" + id + "/publish"), null, hrToken).andExpect(status().isOk());
        setNow("2026-11-26T10:00");
        return id;
    }

    private ResultActions asUser(MockHttpServletRequestBuilder request, String json, String token)
            throws Exception {
        request.header("Authorization", "Bearer " + token);
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mockMvc.perform(request);
    }
}
