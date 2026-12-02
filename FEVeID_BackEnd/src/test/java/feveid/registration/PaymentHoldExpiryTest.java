package feveid.registration;

import com.jayway.jsonpath.JsonPath;
import feveid.account.enums.AccountRole;
import feveid.common.config.TimeConfig;
import feveid.common.exception.ConflictException;
import feveid.payment.dto.SepayWebhookRequest;
import feveid.payment.entity.PaymentTransaction;
import feveid.payment.enums.PaymentOutcome;
import feveid.payment.repository.PaymentTransactionRepository;
import feveid.payment.service.PaymentWebhookService;
import feveid.registration.enums.RegistrationStatus;
import feveid.registration.service.PaymentHoldExpiryService;
import feveid.support.ApiTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Bài 18.3: giữ chỗ chờ thanh toán quá hạn -> EXPIRED, trả chỗ. Gọi thẳng service với đồng hồ giả, không chờ
// hẹn giờ thật (job không tự chạy trong test: app.scheduling.enabled=false). Phần hẹn giờ thử riêng ở
// PaymentHoldExpirySchedulingTest
class PaymentHoldExpiryTest extends ApiTestSupport {
    private static final String WEBHOOK = "/api/payments/sepay/webhook";
    private static final String KEY = "Apikey test-webhook-key";
    private static final long PRICE = 50_000;

    @MockitoBean
    private Clock clock;
    @Autowired
    private PaymentHoldExpiryService paymentHoldExpiryService;
    @Autowired
    private PaymentWebhookService paymentWebhookService;
    @Autowired
    private PaymentTransactionRepository paymentTransactionRepository;

    private String hrToken;
    private String anToken;
    private String binhToken;
    private String chiToken;

    private static final String SCHEDULE = """
            {"phases": [
              {"name": "Coming soon", "startsAt": "2026-12-01T00:00:00+07:00", "kind": "UPCOMING"},
              {"name": "Check-in",    "startsAt": "2026-12-05T08:00:00+07:00", "kind": "ONGOING"},
              {"name": "Done",        "startsAt": "2026-12-05T17:00:00+07:00", "kind": "COMPLETED"}
            ]}
            """;

    @BeforeEach
    void setUp() throws Exception {
        cleanDatabase();
        createMember("hr@feveid.test", AccountRole.HR, "Le Thi HR");
        createMember("an@feveid.test", AccountRole.MEMBER, "Nguyen Van An");
        createMember("binh@feveid.test", AccountRole.MEMBER, "Tran Thi Binh");
        createMember("chi@feveid.test", AccountRole.MEMBER, "Pham Van Chi");
        hrToken = tokenOf("hr@feveid.test");
        anToken = tokenOf("an@feveid.test");
        binhToken = tokenOf("binh@feveid.test");
        chiToken = tokenOf("chi@feveid.test");
    }

    // ---------- Mốc thời gian (đăng ký lúc 10:00, giữ chỗ 15 phút -> hạn 10:15:00) ----------

    @Test
    void beforeDeadline_staysPending() throws Exception {
        long registrationId = registerPending(publishedEvent(PRICE, 100), anToken).id();

        setNow("2026-11-26T10:14:59");
        assertThat(paymentHoldExpiryService.expireOverdue()).isZero();

        assertThat(statusOf(registrationId)).isEqualTo(RegistrationStatus.PENDING_PAYMENT);
    }

    @Test
    void atDeadline_expires() throws Exception {
        long registrationId = registerPending(publishedEvent(PRICE, 100), anToken).id();

        setNow("2026-11-26T10:15:00");
        assertThat(paymentHoldExpiryService.expireOverdue()).isEqualTo(1);

        assertThat(statusOf(registrationId)).isEqualTo(RegistrationStatus.EXPIRED);
    }

    @Test
    void runningAgain_changesNothing() throws Exception {
        registerPending(publishedEvent(PRICE, 100), anToken);

        setNow("2026-11-26T10:20");
        assertThat(paymentHoldExpiryService.expireOverdue()).isEqualTo(1);
        assertThat(paymentHoldExpiryService.expireOverdue()).isZero();
    }

    // ---------- Chỉ đụng tới đúng dòng cần đụng ----------

    @Test
    void onlyOverduePendingAreExpired() throws Exception {
        long event = publishedEvent(PRICE, 100);
        long anOverdue = registerPending(event, anToken).id();                 // 10:00, hạn 10:15
        Pending binh = registerPending(event, binhToken);                      // 10:00, đã trả tiền
        webhook(binh.code(), 1).andExpect(status().isOk());
        long chiCancelled = registerPending(event, chiToken).id();             // 10:00, tự hủy
        asUser(post("/api/registrations/" + chiCancelled + "/cancel"), null, chiToken)
                .andExpect(status().isOk());
        long laterEvent = publishedEvent(PRICE, 100);
        setNow("2026-11-26T10:10");
        long anNotYet = registerPending(laterEvent, anToken).id();             // 10:10, hạn 10:25
        long freeEvent = publishedEvent(0, 100);
        long anFree = registerFree(freeEvent, anToken);                        // miễn phí: không có hạn

        setNow("2026-11-26T10:20");
        assertThat(paymentHoldExpiryService.expireOverdue()).isEqualTo(1);

        assertThat(statusOf(anOverdue)).isEqualTo(RegistrationStatus.EXPIRED);
        // Đã trả tiền: payment_expires_at vẫn là 10:15 nhưng không còn PENDING -> không được đụng
        assertThat(statusOf(binh.id())).isEqualTo(RegistrationStatus.CONFIRMED);
        assertThat(statusOf(chiCancelled)).isEqualTo(RegistrationStatus.CANCELLED);
        assertThat(statusOf(anNotYet)).isEqualTo(RegistrationStatus.PENDING_PAYMENT);
        assertThat(statusOf(anFree)).isEqualTo(RegistrationStatus.CONFIRMED);
    }

    // ---------- Hệ quả cho người dùng ----------

    @Test
    void expiredHold_freesTheSeat() throws Exception {
        long event = publishedEvent(PRICE, 1);
        registerPending(event, anToken);
        // An đang giữ chỗ duy nhất
        register(event, binhToken).andExpect(status().isConflict());

        setNow("2026-11-26T10:16");
        paymentHoldExpiryService.expireOverdue();

        register(event, binhToken)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"));
    }

    @Test
    void expired_showsInMyRegistrations_withoutPaymentBlock() throws Exception {
        registerPending(publishedEvent(PRICE, 100), anToken);

        setNow("2026-11-26T10:20");
        paymentHoldExpiryService.expireOverdue();

        asUser(get("/api/registrations/me"), null, anToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("EXPIRED"))
                .andExpect(jsonPath("$[0].cancellable").value(false))
                .andExpect(jsonPath("$[0].payment").doesNotExist());
    }

    @Test
    void expired_canRegisterAgain_withNewCode() throws Exception {
        long event = publishedEvent(PRICE, 100);
        Pending first = registerPending(event, anToken);

        setNow("2026-11-26T10:20");
        paymentHoldExpiryService.expireOverdue();
        Pending second = registerPending(event, anToken);

        assertThat(second.id()).isNotEqualTo(first.id());
        assertThat(second.code()).isNotEqualTo(first.code());
        assertThat(statusOf(first.id())).isEqualTo(RegistrationStatus.EXPIRED);
        assertThat(statusOf(second.id())).isEqualTo(RegistrationStatus.PENDING_PAYMENT);
    }

    @Test
    void expired_lateMoney_staysExpired_recordsNotPending() throws Exception {
        // Tiền về sau khi job đã nhả chỗ (chỗ có thể đã thuộc người khác) -> không tự xác nhận, vào đối soát
        Pending an = registerPending(publishedEvent(PRICE, 100), anToken);
        setNow("2026-11-26T10:20");
        paymentHoldExpiryService.expireOverdue();

        webhook(an.code(), 1).andExpect(status().isOk());

        assertThat(statusOf(an.id())).isEqualTo(RegistrationStatus.EXPIRED);
        assertThat(paymentTransactionRepository.findAllByOrderByIdAsc())
                .extracting(PaymentTransaction::getOutcome)
                .containsExactly(PaymentOutcome.NOT_PENDING);
    }

    // ---------- Chạy đồng thời với webhook ----------

    @Test
    void race_expireVsPayment_neverExpiresAPaidTicket() throws Exception {
        // Tiền về đúng lúc job đang nhả chỗ quá hạn. Chỉ có 2 kết cục đúng:
        //  (a) job trước: EXPIRED, giao dịch NOT_PENDING (tiền vào đối soát để hoàn)
        //  (b) tiền trước: CONFIRMED, giao dịch MATCHED, job bỏ qua dòng này
        // Sai (lost update): giao dịch MATCHED mà đăng ký EXPIRED = đã thu tiền nhưng mất vé.
        // Lặp nhiều vòng vì 2 luồng phải chen nhau đúng khoảnh khắc mới lộ lỗi
        for (int round = 0; round < 15; round++) {
            Pending an = registerPending(publishedEvent(PRICE, 100), anToken);
            long txId = 1000 + round;
            SepayWebhookRequest request = new SepayWebhookRequest(txId, "MBBank", "2026-11-26 10:19:00",
                    "0123456789", null, an.code(), "in", PRICE, "FT2633012345");
            setNow("2026-11-26T10:20");

            List<Boolean> results = race(List.of(
                    () -> paymentHoldExpiryService.expireOverdue(),
                    () -> { paymentWebhookService.handle(request); return null; }));

            assertThat(results).as("vòng %d", round).containsOnly(true);
            PaymentOutcome outcome = paymentTransactionRepository.findAllByOrderByIdAsc().stream()
                    .filter(tx -> tx.getProviderTxId() == txId)
                    .findFirst().orElseThrow().getOutcome();
            RegistrationStatus finalStatus = statusOf(an.id());
            if (outcome == PaymentOutcome.MATCHED) {
                assertThat(finalStatus).as("vòng %d: đã nhận tiền", round).isEqualTo(RegistrationStatus.CONFIRMED);
            } else {
                assertThat(outcome).as("vòng %d", round).isEqualTo(PaymentOutcome.NOT_PENDING);
                assertThat(finalStatus).as("vòng %d", round).isEqualTo(RegistrationStatus.EXPIRED);
            }
        }
    }

    // ---------- Hỗ trợ ----------

    private record Pending(long id, String code) {
    }

    private Pending registerPending(long eventId, String token) throws Exception {
        String body = register(eventId, token)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
                .andReturn().getResponse().getContentAsString();
        return new Pending(((Number) JsonPath.read(body, "$.id")).longValue(),
                JsonPath.read(body, "$.payment.paymentCode"));
    }

    private long registerFree(long eventId, String token) throws Exception {
        String body = register(eventId, token)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private ResultActions register(long eventId, String token) throws Exception {
        return asUser(post("/api/registrations"), "{\"eventId\": " + eventId + "}", token);
    }

    private ResultActions webhook(String content, long txId) throws Exception {
        return mockMvc.perform(post(WEBHOOK)
                .header("Authorization", KEY)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"id": %d, "gateway": "MBBank", "transactionDate": "2026-11-26 10:05:00",
                         "accountNumber": "0123456789", "content": "%s", "transferType": "in",
                         "transferAmount": %d, "referenceCode": "FT2633012345"}
                        """.formatted(txId, content, PRICE)));
    }

    private RegistrationStatus statusOf(long registrationId) {
        return registrationRepository.findById(registrationId).orElseThrow().getStatus();
    }

    // Chạy các việc cùng lúc (súng lệnh CountDownLatch như PaymentWebhookTest). true = xong, false = bị 409.
    // Lỗi khác làm test đỏ ngay ở future.get
    private List<Boolean> race(List<Callable<?>> actions) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(actions.size());
        CountDownLatch startGun = new CountDownLatch(1);
        try {
            List<Future<Boolean>> futures = new ArrayList<>();
            for (Callable<?> action : actions) {
                futures.add(pool.submit(() -> {
                    startGun.await();
                    try {
                        action.call();
                        return true;
                    } catch (ConflictException e) {
                        return false;
                    }
                }));
            }
            startGun.countDown();
            List<Boolean> results = new ArrayList<>();
            for (Future<Boolean> future : futures) {
                results.add(future.get(30, TimeUnit.SECONDS));
            }
            return results;
        } finally {
            pool.shutdownNow();
        }
    }

    // Giờ Việt Nam, có thể kèm giây: "2026-11-26T10:14:59"
    private void setNow(String vnLocalDateTime) {
        when(clock.getZone()).thenReturn(TimeConfig.CLUB_ZONE);
        when(clock.instant()).thenReturn(
                LocalDateTime.parse(vnLocalDateTime).atZone(TimeConfig.CLUB_ZONE).toInstant());
    }

    // Sự kiện mở đăng ký 25/11 -> 04/12, diễn ra 05/12. price = 0 là miễn phí.
    // Xong thì đồng hồ ở 26/11 10:00
    private long publishedEvent(long price, int capacity) throws Exception {
        setNow("2026-11-25T10:00");
        String body = asUser(post("/api/events"), """
                {"name": "Đêm nhạc", "visibility": "PUBLIC", "capacity": %d, "price": %d,
                 "registrationOpensAt": "2026-11-25T00:00:00+07:00",
                 "registrationClosesAt": "2026-12-04T23:59:00+07:00"}
                """.formatted(capacity, price), hrToken)
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(body, "$.id")).longValue();
        asUser(put("/api/events/" + id + "/phases"), SCHEDULE, hrToken).andExpect(status().isOk());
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
