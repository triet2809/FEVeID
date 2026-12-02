package feveid.payment;

import com.jayway.jsonpath.JsonPath;
import feveid.account.enums.AccountRole;
import feveid.common.config.TimeConfig;
import feveid.common.exception.ConflictException;
import feveid.payment.dto.ResolvePaymentRequest;
import feveid.payment.dto.SepayWebhookRequest;
import feveid.payment.entity.PaymentTransaction;
import feveid.payment.enums.PaymentOutcome;
import feveid.payment.enums.PaymentResolution;
import feveid.payment.repository.PaymentTransactionRepository;
import feveid.payment.service.PaymentReconciliationService;
import feveid.payment.service.PaymentWebhookService;
import feveid.registration.enums.RegistrationStatus;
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

import static feveid.payment.service.impl.PaymentReconciliationServiceImpl.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Bài 18.4: trang đối soát giao dịch tiền vào cho HR/BCN (requirements.md 12.2).
// Giao dịch được tạo qua webhook thật (Bài 18.2) để dữ liệu giống hệt lúc chạy thật
class PaymentReconciliationTest extends ApiTestSupport {
    private static final String WEBHOOK = "/api/payments/sepay/webhook";
    private static final String KEY = "Apikey test-webhook-key";
    private static final String LIST = "/api/payments/transactions";
    private static final long PRICE = 50_000;
    // Đúng định dạng FEV + 8 ký tự nhưng không phải mã của đăng ký nào
    private static final String NOBODY_CODE = "FEVZZZZ2222";

    @MockitoBean
    private Clock clock;
    @Autowired
    private PaymentTransactionRepository paymentTransactionRepository;
    @Autowired
    private PaymentReconciliationService reconciliationService;
    @Autowired
    private PaymentWebhookService webhookService;

    private String hrToken;
    private String presidentToken;
    private String anToken;
    private long eventId;
    // Đăng ký PENDING_PAYMENT của An và mã thanh toán của nó
    private long anRegistrationId;
    private String anCode;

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
        createMember("bcn@feveid.test", AccountRole.PRESIDENT, "Pham BCN");
        createMember("an@feveid.test", AccountRole.MEMBER, "Nguyen Van An");
        hrToken = tokenOf("hr@feveid.test");
        presidentToken = tokenOf("bcn@feveid.test");
        anToken = tokenOf("an@feveid.test");
        eventId = publishedPaidEvent();
        String body = register(anToken).andExpect(status().isCreated()).andReturn().getResponse()
                .getContentAsString();
        anRegistrationId = ((Number) JsonPath.read(body, "$.id")).longValue();
        anCode = JsonPath.read(body, "$.payment.paymentCode");
    }

    // ---------- Quyền ----------

    @Test
    void member_cannotSeeOrResolve_403() throws Exception {
        long txId = webhook(1, PRICE, "khong co ma");

        asUser(get(LIST), null, anToken).andExpect(status().isForbidden());
        asUser(post(LIST + "/" + txId + "/resolve"), resolveJson("NO_ACTION", null, "x"), anToken)
                .andExpect(status().isForbidden());
    }

    @Test
    void notLoggedIn_401() throws Exception {
        mockMvc.perform(get(LIST)).andExpect(status().isUnauthorized());
    }

    @Test
    void president_canSee() throws Exception {
        webhook(1, PRICE, "khong co ma");

        asUser(get(LIST), null, presidentToken).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    // ---------- Danh sách ----------

    @Test
    void needsReview_isDefault_excludesMatched_newestFirst() throws Exception {
        webhook(1, PRICE, anCode);                       // MATCHED: tự xác nhận xong, không cần xem
        setNow("2026-11-26T10:01");
        webhook(2, PRICE, "NGUYEN VAN AN chuyen tien");  // NO_CODE
        setNow("2026-11-26T10:02");
        webhook(3, PRICE, NOBODY_CODE);                  // UNKNOWN_CODE

        asUser(get(LIST), null, hrToken).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].providerTxId").value(3))
                .andExpect(jsonPath("$.content[0].outcome").value("UNKNOWN_CODE"))
                .andExpect(jsonPath("$.content[0].needsReview").value(true))
                .andExpect(jsonPath("$.content[1].providerTxId").value(2))
                .andExpect(jsonPath("$.content[1].registration").doesNotExist());
        asUser(get(LIST + "?filter=ALL"), null, hrToken)
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content[2].outcome").value("MATCHED"))
                .andExpect(jsonPath("$.content[2].needsReview").value(false));
        asUser(get(LIST + "?filter=RESOLVED"), null, hrToken)
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void row_showsRegistrationToCompareWith() throws Exception {
        webhook(1, 40_000, anCode); // UNDERPAID

        asUser(get(LIST), null, hrToken).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].amount").value(40_000))
                .andExpect(jsonPath("$.content[0].outcome").value("UNDERPAID"))
                .andExpect(jsonPath("$.content[0].paymentCode").value(anCode))
                .andExpect(jsonPath("$.content[0].registration.id").value(anRegistrationId))
                .andExpect(jsonPath("$.content[0].registration.eventId").value(eventId))
                .andExpect(jsonPath("$.content[0].registration.eventName").value("Đêm nhạc"))
                .andExpect(jsonPath("$.content[0].registration.fullName").value("Nguyen Van An"))
                .andExpect(jsonPath("$.content[0].registration.email").value("an@feveid.test"))
                .andExpect(jsonPath("$.content[0].registration.member").value(true))
                .andExpect(jsonPath("$.content[0].registration.amount").value(PRICE))
                .andExpect(jsonPath("$.content[0].registration.status").value("PENDING_PAYMENT"));
    }

    @Test
    void paging() throws Exception {
        for (int i = 1; i <= 3; i++) {
            setNow("2026-11-26T10:0" + i);
            webhook(i, PRICE, "khong co ma " + i);
        }

        asUser(get(LIST + "?page=1&size=2"), null, hrToken).andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].providerTxId").value(1))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    // ---------- Xử lý: hoàn tiền / không cần làm gì ----------

    @Test
    void refunded_overpaid_movesToResolved() throws Exception {
        long txId = webhook(1, 60_000, anCode); // OVERPAID: vé đã xác nhận, còn 10.000 đ thừa
        setNow("2026-11-26T11:00");

        asUser(post(LIST + "/" + txId + "/resolve"), resolveJson("REFUNDED", null, "  Đã hoàn 10.000 đ qua MB  "),
                hrToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resolution").value("REFUNDED"))
                .andExpect(jsonPath("$.resolutionNote").value("Đã hoàn 10.000 đ qua MB"))
                .andExpect(jsonPath("$.resolvedByName").value("Le Thi HR"))
                .andExpect(jsonPath("$.resolvedAt").value("2026-11-26T04:00:00Z"))
                .andExpect(jsonPath("$.resolvedRegistration").doesNotExist())
                .andExpect(jsonPath("$.needsReview").value(false));

        asUser(get(LIST), null, hrToken).andExpect(jsonPath("$.totalElements").value(0));
        asUser(get(LIST + "?filter=RESOLVED"), null, hrToken)
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].resolution").value("REFUNDED"));
        // Hoàn phần thừa không đụng tới vé
        assertThat(statusOf(anRegistrationId)).isEqualTo(RegistrationStatus.CONFIRMED);
    }

    @Test
    void noAction_isRecorded() throws Exception {
        long txId = webhook(1, 200_000, "UNG HO CLB");

        asUser(post(LIST + "/" + txId + "/resolve"), resolveJson("NO_ACTION", null, "Tiền tài trợ"), hrToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resolution").value("NO_ACTION"));
    }

    @Test
    void invalidRequests_400_andNothingSaved() throws Exception {
        long txId = webhook(1, PRICE, "khong co ma");
        String url = LIST + "/" + txId + "/resolve";

        asUser(post(url), resolveJson("REFUNDED", null, "   "), hrToken).andExpect(status().isBadRequest());
        asUser(post(url), "{\"note\": \"thiếu cách xử lý\"}", hrToken).andExpect(status().isBadRequest());
        asUser(post(url), resolveJson("CONFIRMED_REGISTRATION", null, "quên mã"), hrToken)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(CODE_REQUIRED));
        asUser(post(url), resolveJson("REFUNDED", anCode, "mã thừa"), hrToken)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(CODE_NOT_ALLOWED));
        asUser(post(url), resolveJson("CONFIRMED_REGISTRATION", "FEV123", "mã sai dạng"), hrToken)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(INVALID_CODE));

        assertThat(transaction(txId).getResolution()).isNull();
    }

    @Test
    void matched_cannotBeResolved_409() throws Exception {
        long txId = webhook(1, PRICE, anCode);

        asUser(post(LIST + "/" + txId + "/resolve"), resolveJson("NO_ACTION", null, "x"), hrToken)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(NOT_REVIEWABLE));
    }

    @Test
    void resolveTwice_409() throws Exception {
        long txId = webhook(1, PRICE, "khong co ma");
        String url = LIST + "/" + txId + "/resolve";

        asUser(post(url), resolveJson("REFUNDED", null, "Đã hoàn"), hrToken).andExpect(status().isOk());
        asUser(post(url), resolveJson("NO_ACTION", null, "Bấm lại"), presidentToken)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ALREADY_RESOLVED));

        assertThat(transaction(txId).getResolution()).isEqualTo(PaymentResolution.REFUNDED);
    }

    @Test
    void unknownTransaction_404() throws Exception {
        asUser(post(LIST + "/999999/resolve"), resolveJson("NO_ACTION", null, "x"), hrToken)
                .andExpect(status().isNotFound());
    }

    // ---------- Xử lý: xác nhận tay một đăng ký ----------

    @Test
    void noCode_confirmByPaymentCode_confirmsRegistration() throws Exception {
        long txId = webhook(1, PRICE, "NGUYEN VAN AN chuyen tien su kien");

        // HR gõ chữ thường vẫn được (mã tìm theo chữ hoa)
        asUser(post(LIST + "/" + txId + "/resolve"),
                resolveJson("CONFIRMED_REGISTRATION", anCode.toLowerCase(), "An gửi ảnh chuyển khoản qua Zalo"),
                hrToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resolution").value("CONFIRMED_REGISTRATION"))
                .andExpect(jsonPath("$.resolvedRegistration.id").value(anRegistrationId))
                .andExpect(jsonPath("$.resolvedRegistration.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.registration").doesNotExist());

        assertThat(statusOf(anRegistrationId)).isEqualTo(RegistrationStatus.CONFIRMED);
        asUser(get("/api/registrations/me"), null, anToken)
                .andExpect(jsonPath("$[0].status").value("CONFIRMED"))
                .andExpect(jsonPath("$[0].payment").doesNotExist());
    }

    @Test
    void underpaidTwice_confirmWithSecondTransfer() throws Exception {
        long first = webhook(1, 30_000, anCode);
        long second = webhook(2, 20_000, anCode);
        assertThat(transaction(second).getOutcome()).isEqualTo(PaymentOutcome.UNDERPAID);

        resolve(second, PaymentResolution.CONFIRMED_REGISTRATION, anCode, "Gộp 2 lần chuyển 30k + 20k");
        resolve(first, PaymentResolution.NO_ACTION, null, "Đã gộp vào giao dịch 2");

        assertThat(statusOf(anRegistrationId)).isEqualTo(RegistrationStatus.CONFIRMED);
    }

    @Test
    void latePayment_reRegister_thenConfirmNewRegistration() throws Exception {
        // Tiền về sau khi đăng ký đã EXPIRED (job 18.3 đã nhả chỗ) -> NOT_PENDING, vé cũ không sống lại
        setRegistrationStatus(anRegistrationId, RegistrationStatus.EXPIRED);
        long txId = webhook(1, PRICE, anCode);
        assertThat(transaction(txId).getOutcome()).isEqualTo(PaymentOutcome.NOT_PENDING);

        // Xác nhận vào đăng ký cũ: không được
        asUser(post(LIST + "/" + txId + "/resolve"), resolveJson("CONFIRMED_REGISTRATION", anCode, "x"), hrToken)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(REGISTRATION_NOT_PENDING));
        assertThat(transaction(txId).getResolution()).isNull();

        // An đăng ký lại (giành chỗ như mọi người), HR dùng tiền cũ cho mã mới -> không phải chuyển lần nữa
        String body = register(anToken).andExpect(status().isCreated()).andReturn().getResponse()
                .getContentAsString();
        long newId = ((Number) JsonPath.read(body, "$.id")).longValue();
        String newCode = JsonPath.read(body, "$.payment.paymentCode");

        asUser(post(LIST + "/" + txId + "/resolve"),
                resolveJson("CONFIRMED_REGISTRATION", newCode, "Tiền về muộn, dùng cho đăng ký mới"), hrToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registration.id").value(anRegistrationId))
                .andExpect(jsonPath("$.registration.status").value("EXPIRED"))
                .andExpect(jsonPath("$.resolvedRegistration.id").value(newId));
        assertThat(statusOf(newId)).isEqualTo(RegistrationStatus.CONFIRMED);
    }

    @Test
    void confirm_unknownCode_404() throws Exception {
        long txId = webhook(1, PRICE, "khong co ma");

        asUser(post(LIST + "/" + txId + "/resolve"), resolveJson("CONFIRMED_REGISTRATION", NOBODY_CODE, "x"),
                hrToken)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(REGISTRATION_NOT_FOUND));
    }

    @Test
    void confirm_alreadyConfirmedRegistration_409() throws Exception {
        // Đăng ký đã CONFIRMED (đã trả bằng webhook) -> không xác nhận thêm lần nữa bằng tiền khác
        webhook(1, PRICE, anCode);
        long txId = webhook(2, PRICE, "chuyen nham lan 2");

        asUser(post(LIST + "/" + txId + "/resolve"), resolveJson("CONFIRMED_REGISTRATION", anCode, "x"), hrToken)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(REGISTRATION_NOT_PENDING));
    }

    // ---------- Đồng thời ----------

    @Test
    void race_twoStaffResolveSameTransaction_onlyOneWins() throws Exception {
        long txId = webhook(1, PRICE, "khong co ma");

        List<Boolean> results = race(List.of(
                () -> resolve(txId, PaymentResolution.REFUNDED, null, "HR hoàn"),
                () -> reconciliationService.resolve("bcn@feveid.test", txId,
                        new ResolvePaymentRequest(PaymentResolution.NO_ACTION, null, "BCN bỏ qua"))));

        assertThat(results).containsExactlyInAnyOrder(true, false);
        assertThat(transaction(txId).getResolution()).isNotNull();
    }

    // Không khóa dòng đăng ký thì cả 2 cùng đọc thấy PENDING_PAYMENT và cùng "xác nhận": 2 giao dịch cho 1 vé
    @Test
    void race_twoTransactionsConfirmSameRegistration_onlyOneConfirms() throws Exception {
        for (int round = 0; round < 10; round++) {
            String code = guestCode(round);
            long tx1 = webhook(100 + 2L * round, PRICE, "khach chuyen lan 1");
            long tx2 = webhook(101 + 2L * round, PRICE, "khach chuyen lan 2");

            List<Boolean> results = race(List.of(
                    () -> resolve(tx1, PaymentResolution.CONFIRMED_REGISTRATION, code, "lần 1"),
                    () -> resolve(tx2, PaymentResolution.CONFIRMED_REGISTRATION, code, "lần 2")));

            assertThat(results).as("vòng %d", round).containsExactlyInAnyOrder(true, false);
        }
    }

    // HR xác nhận tay đúng lúc tiền thật về qua webhook: chỉ một bên được xác nhận vé
    @Test
    void race_manualConfirmVsWebhook_ticketConfirmedOnce() throws Exception {
        for (int round = 0; round < 10; round++) {
            String code = guestCode(round);
            long manualTx = webhook(200 + 2L * round, PRICE, "khach chuyen khong ghi ma");
            long webhookTxId = 201 + 2L * round;

            List<Boolean> results = race(List.of(
                    () -> resolve(manualTx, PaymentResolution.CONFIRMED_REGISTRATION, code, "xác nhận tay"),
                    () -> {
                        webhookService.handle(request(webhookTxId, PRICE, code));
                        return null;
                    }));

            boolean manualWon = results.get(0);
            PaymentOutcome webhookOutcome = paymentTransactionRepository.findAllByOrderByIdAsc().stream()
                    .filter(tx -> tx.getProviderTxId() == webhookTxId).findFirst().orElseThrow().getOutcome();
            assertThat(webhookOutcome).as("vòng %d", round)
                    .isEqualTo(manualWon ? PaymentOutcome.NOT_PENDING : PaymentOutcome.MATCHED);
        }
    }

    // ---------- Hỗ trợ ----------

    // Gửi webhook, trả về id (trong DB) của giao dịch vừa ghi
    private long webhook(long providerTxId, long amount, String content) throws Exception {
        mockMvc.perform(post(WEBHOOK).header("Authorization", KEY).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id": %d, "gateway": "MBBank", "transactionDate": "2026-11-26 10:05:00",
                                 "accountNumber": "0123456789", "content": "%s", "transferType": "in",
                                 "transferAmount": %d, "referenceCode": "FT2633012345"}
                                """.formatted(providerTxId, content, amount)))
                .andExpect(status().isOk());
        return paymentTransactionRepository.findAllByOrderByIdAsc().stream()
                .filter(tx -> tx.getProviderTxId() == providerTxId)
                .findFirst().orElseThrow().getId();
    }

    private static SepayWebhookRequest request(long id, long amount, String content) {
        return new SepayWebhookRequest(id, "MBBank", "2026-11-26 10:05:00", "0123456789", null, content,
                "in", amount, "FT2633012345");
    }

    private Object resolve(long txId, PaymentResolution resolution, String code, String note) {
        return reconciliationService.resolve("hr@feveid.test", txId,
                new ResolvePaymentRequest(resolution, code, note));
    }

    private static String resolveJson(String resolution, String code, String note) {
        return """
                {"resolution": "%s", "paymentCode": %s, "note": "%s"}
                """.formatted(resolution, code == null ? "null" : "\"" + code + "\"", note);
    }

    // Một khách mới đăng ký sự kiện (mỗi vòng race một người), trả về mã thanh toán
    private String guestCode(int round) throws Exception {
        String body = mockMvc.perform(post("/api/public/events/" + eventId + "/registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName": "Khach %d", "email": "khach%d@gmail.com", "phone": "0912345678",
                                 "school": "FPTU"}
                                """.formatted(round, round)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.payment.paymentCode");
    }

    private PaymentTransaction transaction(long id) {
        return paymentTransactionRepository.findById(id).orElseThrow();
    }

    private RegistrationStatus statusOf(long registrationId) {
        return registrationRepository.findById(registrationId).orElseThrow().getStatus();
    }

    private void setRegistrationStatus(long registrationId, RegistrationStatus status) {
        jdbcTemplate.update("UPDATE registrations SET status = ? WHERE id = ?", status.name(), registrationId);
    }

    // Chạy các việc CÙNG LÚC (bắn súng xuất phát), trả về true = thành công, false = bị từ chối 409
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
        asUser(put("/api/events/" + id + "/phases"), SCHEDULE, hrToken).andExpect(status().isOk());
        asUser(post("/api/events/" + id + "/publish"), null, hrToken).andExpect(status().isOk());
        setNow("2026-11-26T10:00");
        return id;
    }

    private ResultActions register(String token) throws Exception {
        return asUser(post("/api/registrations"), "{\"eventId\": " + eventId + "}", token);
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
