package feveid.registration;

import com.jayway.jsonpath.JsonPath;
import feveid.account.enums.AccountRole;
import feveid.common.config.TimeConfig;
import feveid.registration.entity.Registration;
import feveid.registration.enums.RegistrationStatus;
import feveid.support.ApiTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Clock;
import java.time.LocalDateTime;

import static feveid.event.service.impl.EventServiceImpl.PRICE_LOCKED;
import static feveid.registration.service.impl.RegistrationServiceImpl.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Bài 18.1: sự kiện có phí -> đăng ký PENDING_PAYMENT + thông tin chuyển khoản, giữ chỗ 15 phút.
// Tài khoản nhận tiền giả nằm trong application-test.properties
class PaidRegistrationTest extends ApiTestSupport {

    @MockitoBean
    private Clock clock;

    private String hrToken;
    private String anToken;
    private String binhToken;

    private static final String CODE_PATTERN = "^FEV[ABCDEFGHJKMNPQRSTUVWXYZ23456789]{8}$";

    // Đăng ký 25/11 00:00 -> 04/12 23:59; diễn ra 05/12 (giờ VN)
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
        createMember("binh@feveid.test", AccountRole.MEMBER, "Tran Binh");
        hrToken = tokenOf("hr@feveid.test");
        anToken = tokenOf("an@feveid.test");
        binhToken = tokenOf("binh@feveid.test");
        setNow("2026-11-26T10:00");
    }

    // ---------- Giá vé ----------

    @Test
    void createEvent_withPrice_returnsPrice() throws Exception {
        asUser(post("/api/events"), eventJson(100, 50_000L), hrToken)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.price").value(50_000));
    }

    @Test
    void createEvent_withoutPrice_isFree() throws Exception {
        asUser(post("/api/events"), eventJson(100, null), hrToken)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.price").value(0));
    }

    @Test
    void createEvent_negativeOrHugePrice_returns400() throws Exception {
        asUser(post("/api/events"), eventJson(100, -1L), hrToken).andExpect(status().isBadRequest());
        asUser(post("/api/events"), eventJson(100, 10_000_001L), hrToken).andExpect(status().isBadRequest());
    }

    @Test
    void publicEvent_showsPrice() throws Exception {
        long eventId = publishedEvent(100, 50_000L);

        mockMvc.perform(get("/api/public/events/" + eventId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(50_000));
    }

    @Test
    void updatePrice_noRegistrations_returns200() throws Exception {
        long eventId = publishedEvent(100, 50_000L);

        asUser(put("/api/events/" + eventId), eventJson(100, 70_000L), hrToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(70_000));
    }

    @Test
    void updatePrice_withActiveRegistration_returns409() throws Exception {
        long eventId = publishedEvent(100, 50_000L);
        register(eventId, anToken).andExpect(status().isCreated());

        asUser(put("/api/events/" + eventId), eventJson(100, 70_000L), hrToken)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(PRICE_LOCKED));
        // Sửa thông tin khác mà giữ nguyên giá thì vẫn được
        asUser(put("/api/events/" + eventId), eventJson(200, 50_000L), hrToken)
                .andExpect(status().isOk());
    }

    @Test
    void updatePrice_freeToPaid_withRegistration_returns409() throws Exception {
        long eventId = publishedEvent(100, null);
        register(eventId, anToken).andExpect(status().isCreated());

        asUser(put("/api/events/" + eventId), eventJson(100, 50_000L), hrToken)
                .andExpect(status().isConflict());
    }

    // ---------- Đăng ký ----------

    @Test
    void register_paidEvent_returnsPendingPayment_withInstructions() throws Exception {
        long eventId = publishedEvent(100, 50_000L);

        String body = register(eventId, anToken)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.amount").value(50_000))
                .andExpect(jsonPath("$.payment.amount").value(50_000))
                .andExpect(jsonPath("$.payment.paymentCode").value(matchesPattern(CODE_PATTERN)))
                // Giữ chỗ 15 phút tính từ lúc đăng ký (26/11 10:00 giờ VN = 03:00Z)
                .andExpect(jsonPath("$.payment.expiresAt").value("2026-11-26T03:15:00Z"))
                .andExpect(jsonPath("$.payment.bank").value("MBBank"))
                .andExpect(jsonPath("$.payment.accountNumber").value("0123456789"))
                .andExpect(jsonPath("$.payment.accountName").value("NGUYEN VAN TEST"))
                .andReturn().getResponse().getContentAsString();

        String code = JsonPath.read(body, "$.payment.paymentCode");
        assertThat((String) JsonPath.read(body, "$.payment.qrImageUrl"))
                .startsWith("https://qr.sepay.vn/img?")
                .contains("acc=0123456789", "bank=MBBank", "amount=50000", "des=" + code);

        Registration saved = registrationRepository.findAll().getFirst();
        assertThat(saved.getAmount()).isEqualTo(50_000L);
        assertThat(saved.getPaymentCode()).isEqualTo(code);
    }

    @Test
    void register_freeEvent_hasNoPayment() throws Exception {
        long eventId = publishedEvent(100, null);

        register(eventId, anToken)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.amount").doesNotExist())
                .andExpect(jsonPath("$.payment").doesNotExist());
    }

    @Test
    void register_twoMembers_getDifferentCodes() throws Exception {
        long eventId = publishedEvent(100, 50_000L);

        String a = JsonPath.read(register(eventId, anToken).andReturn().getResponse().getContentAsString(),
                "$.payment.paymentCode");
        String b = JsonPath.read(register(eventId, binhToken).andReturn().getResponse().getContentAsString(),
                "$.payment.paymentCode");
        assertThat(a).isNotEqualTo(b);
    }

    @Test
    void pendingPayment_holdsSeat() throws Exception {
        long eventId = publishedEvent(1, 50_000L);
        register(eventId, anToken).andExpect(status().isCreated());

        register(eventId, binhToken)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(FULL));
    }

    @Test
    void pendingPayment_registerAgain_returns409() throws Exception {
        long eventId = publishedEvent(100, 50_000L);
        register(eventId, anToken).andExpect(status().isCreated());

        register(eventId, anToken)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ALREADY_REGISTERED));
    }

    @Test
    void guest_paidEvent_returnsPendingPayment() throws Exception {
        long eventId = publishedEvent(100, 50_000L);

        mockMvc.perform(post("/api/public/events/" + eventId + "/registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName": "Le Khach", "email": "khach@gmail.com", "phone": "0912345678",
                                 "school": "SE180000"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.payment.paymentCode").value(matchesPattern(CODE_PATTERN)));
    }

    // ---------- Khách hỏi trạng thái thanh toán (Bài 18.5) ----------

    @Test
    void guest_paymentStatus_pending_showsHold_withoutPersonalData() throws Exception {
        long eventId = publishedEvent(100, 50_000L);
        String code = guestCode(eventId);

        // Không gửi token: khách không có tài khoản
        mockMvc.perform(get(paymentStatusUrl(eventId, code)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.expiresAt").value("2026-11-26T03:15:00Z"))
                .andExpect(jsonPath("$.email").doesNotExist())
                .andExpect(jsonPath("$.fullName").doesNotExist());
    }

    @Test
    void guest_paymentStatus_afterPaid_returnsConfirmed_withoutHold() throws Exception {
        long eventId = publishedEvent(100, 50_000L);
        String code = guestCode(eventId);
        markConfirmed(registrationRepository.findAll().getFirst().getId());

        mockMvc.perform(get(paymentStatusUrl(eventId, code)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.expiresAt").doesNotExist());
    }

    @Test
    void guest_paymentStatus_lowercaseCode_works() throws Exception {
        long eventId = publishedEvent(100, 50_000L);
        String code = guestCode(eventId);

        mockMvc.perform(get(paymentStatusUrl(eventId, code.toLowerCase())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"));
    }

    @Test
    void guest_paymentStatus_unknownCode_orOtherEvent_returns404() throws Exception {
        long eventId = publishedEvent(100, 50_000L);
        long otherEventId = publishedEvent(100, 50_000L);
        String code = guestCode(eventId);

        mockMvc.perform(get(paymentStatusUrl(eventId, "FEVAAAAAAAA")))
                .andExpect(status().isNotFound());
        mockMvc.perform(get(paymentStatusUrl(otherEventId, code)))
                .andExpect(status().isNotFound());
    }

    // ---------- Hủy ----------

    @Test
    void cancel_pendingPayment_returns200_andFreesSeat() throws Exception {
        long eventId = publishedEvent(1, 50_000L);
        long registrationId = idOf(register(eventId, anToken));

        asUser(post("/api/registrations/" + registrationId + "/cancel"), null, anToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.payment").doesNotExist());
        register(eventId, binhToken).andExpect(status().isCreated());
    }

    @Test
    void cancel_paidAndConfirmed_returns409_andNotCancellable() throws Exception {
        long eventId = publishedEvent(100, 50_000L);
        long registrationId = idOf(register(eventId, anToken));
        markConfirmed(registrationId);  // giả như webhook đã nhận tiền (Bài 18.2)

        asUser(post("/api/registrations/" + registrationId + "/cancel"), null, anToken)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(PAID_CANNOT_CANCEL));
        asUser(get("/api/registrations/me"), null, anToken)
                .andExpect(jsonPath("$[0].status").value("CONFIRMED"))
                .andExpect(jsonPath("$[0].cancellable").value(false))
                .andExpect(jsonPath("$[0].amount").value(50_000))
                .andExpect(jsonPath("$[0].payment").doesNotExist());
    }

    @Test
    void myRegistrations_pending_includesPayment_andCancellable() throws Exception {
        long eventId = publishedEvent(100, 50_000L);
        register(eventId, anToken).andExpect(status().isCreated());

        asUser(get("/api/registrations/me"), null, anToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$[0].cancellable").value(true))
                .andExpect(jsonPath("$[0].payment.qrImageUrl").value(containsString("qr.sepay.vn")));
    }

    // ---------- HR xem danh sách + check-in ----------

    @Test
    void eventRegistrations_showAmountAndCode_forHr() throws Exception {
        long eventId = publishedEvent(100, 50_000L);
        register(eventId, anToken).andExpect(status().isCreated());

        asUser(get("/api/events/" + eventId + "/registrations"), null, hrToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].amount").value(50_000))
                .andExpect(jsonPath("$[0].paymentCode").value(matchesPattern(CODE_PATTERN)));
    }

    @Test
    void checkIn_walkIn_paidEvent_returns409() throws Exception {
        long eventId = publishedEvent(100, 50_000L);
        setNow("2026-12-05T09:00");  // đang diễn ra
        String code = JsonPath.read(asUser(get("/api/events/" + eventId + "/check-in-code"), null, hrToken)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.code");

        // An chưa đăng ký mà quét QR: sự kiện miễn phí thì tạo đăng ký luôn, có phí thì không
        asUser(post("/api/check-ins"), "{\"eventId\": " + eventId + ", \"code\": \"" + code + "\"}", anToken)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(PAID_WALK_IN));
    }

    @Test
    void checkIn_pendingPayment_returns409() throws Exception {
        long eventId = publishedEvent(100, 50_000L);
        register(eventId, anToken).andExpect(status().isCreated());
        setNow("2026-12-05T09:00");
        String code = JsonPath.read(asUser(get("/api/events/" + eventId + "/check-in-code"), null, hrToken)
                .andReturn().getResponse().getContentAsString(), "$.code");

        asUser(post("/api/check-ins"), "{\"eventId\": " + eventId + ", \"code\": \"" + code + "\"}", anToken)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(NOT_CHECKABLE));
    }

    // ---------- Hỗ trợ ----------

    private String guestCode(long eventId) throws Exception {
        String body = mockMvc.perform(post("/api/public/events/" + eventId + "/registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName": "Le Khach", "email": "khach@gmail.com", "phone": "0912345678",
                                 "school": "SE180000"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.payment.paymentCode");
    }

    private static String paymentStatusUrl(long eventId, String code) {
        return "/api/public/events/" + eventId + "/registrations/payment-status/" + code;
    }

    private void markConfirmed(long registrationId) {
        jdbcTemplate.update("UPDATE registrations SET status = ? WHERE id = ?",
                RegistrationStatus.CONFIRMED.name(), registrationId);
    }

    private void setNow(String vnLocalDateTime) {
        when(clock.getZone()).thenReturn(TimeConfig.CLUB_ZONE);
        when(clock.instant()).thenReturn(
                LocalDateTime.parse(vnLocalDateTime).atZone(TimeConfig.CLUB_ZONE).toInstant());
    }

    private static String eventJson(Integer capacity, Long price) {
        return """
                {"name": "Đêm nhạc", "visibility": "PUBLIC", "capacity": %s, "price": %s,
                 "registrationOpensAt": "2026-11-25T00:00:00+07:00",
                 "registrationClosesAt": "2026-12-04T23:59:00+07:00"}
                """.formatted(capacity, price);
    }

    private long publishedEvent(Integer capacity, Long price) throws Exception {
        setNow("2026-11-25T10:00");
        long id = idOf(asUser(post("/api/events"), eventJson(capacity, price), hrToken));
        asUser(put("/api/events/" + id + "/phases"), SCHEDULE, hrToken).andExpect(status().isOk());
        asUser(post("/api/events/" + id + "/publish"), null, hrToken).andExpect(status().isOk());
        setNow("2026-11-26T10:00");
        return id;
    }

    private ResultActions register(long eventId, String token) throws Exception {
        return asUser(post("/api/registrations"), "{\"eventId\": " + eventId + "}", token);
    }

    private static long idOf(ResultActions created) throws Exception {
        String body = created.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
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
