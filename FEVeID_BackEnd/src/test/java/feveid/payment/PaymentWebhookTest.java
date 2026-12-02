package feveid.payment;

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
import feveid.registration.service.RegistrationService;
import feveid.support.ApiTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Clock;
import java.time.Instant;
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

// Bài 18.2: SePay báo tiền vào qua webhook. Các nhóm ca: gửi giả, khớp / không khớp, gửi trùng, gửi đồng thời.
// Khóa webhook giả "test-webhook-key" nằm trong application-test.properties
class PaymentWebhookTest extends ApiTestSupport {
    private static final String WEBHOOK = "/api/payments/sepay/webhook";
    private static final String KEY = "Apikey test-webhook-key";
    private static final long PRICE = 50_000;

    @MockitoBean
    private Clock clock;
    @Autowired
    private PaymentTransactionRepository paymentTransactionRepository;
    @Autowired
    private PaymentWebhookService paymentWebhookService;
    @Autowired
    private RegistrationService registrationService;

    private String hrToken;
    private String anToken;
    private long eventId;
    // Đăng ký PENDING_PAYMENT của An ở eventId và mã thanh toán của nó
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
        createMember("an@feveid.test", AccountRole.MEMBER, "Nguyen Van An");
        hrToken = tokenOf("hr@feveid.test");
        anToken = tokenOf("an@feveid.test");
        eventId = publishedPaidEvent();
        String body = register(eventId, anToken).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        anRegistrationId = ((Number) JsonPath.read(body, "$.id")).longValue();
        anCode = JsonPath.read(body, "$.payment.paymentCode");
    }

    // ---------- Gửi giả ----------

    @Test
    void fake_noAuthorizationHeader_returns401_andNothingChanges() throws Exception {
        mockMvc.perform(post(WEBHOOK).contentType(MediaType.APPLICATION_JSON)
                        .content(payload(1, PRICE, anCode)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));

        assertThat(statusOf(anRegistrationId)).isEqualTo(RegistrationStatus.PENDING_PAYMENT);
        assertThat(transactions()).isEmpty();
    }

    @Test
    void fake_wrongKey_returns401() throws Exception {
        webhook(payload(1, PRICE, anCode), "Apikey doan-bua").andExpect(status().isUnauthorized());

        assertThat(statusOf(anRegistrationId)).isEqualTo(RegistrationStatus.PENDING_PAYMENT);
        assertThat(transactions()).isEmpty();
    }

    @Test
    void fake_loggedInHrToken_returns401() throws Exception {
        // Đăng nhập được (kể cả HR) không có nghĩa là được báo "đã nhận tiền": chỉ SePay có khóa
        webhook(payload(1, PRICE, anCode), "Bearer " + hrToken).andExpect(status().isUnauthorized());

        assertThat(statusOf(anRegistrationId)).isEqualTo(RegistrationStatus.PENDING_PAYMENT);
    }

    @Test
    void missingRequiredFields_returns400() throws Exception {
        webhook("""
                {"id": 1, "transferType": "in", "content": "%s"}
                """.formatted(anCode), KEY).andExpect(status().isBadRequest());
    }

    // ---------- Khớp ----------

    @Test
    void exactAmount_confirms_andRecordsMatched() throws Exception {
        webhook(payload(92704, PRICE, anCode + " chuyen tien"), KEY)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        assertThat(statusOf(anRegistrationId)).isEqualTo(RegistrationStatus.CONFIRMED);
        PaymentTransaction tx = onlyTransaction();
        assertThat(tx.getProviderTxId()).isEqualTo(92704L);
        assertThat(tx.getAmount()).isEqualTo(PRICE);
        assertThat(tx.getOutcome()).isEqualTo(PaymentOutcome.MATCHED);
        assertThat(tx.getPaymentCode()).isEqualTo(anCode);
        assertThat(registrationIdOf(tx)).isEqualTo(anRegistrationId);
        // "2026-11-26 10:05:00" giờ VN
        assertThat(tx.getTransferredAt()).isEqualTo(Instant.parse("2026-11-26T03:05:00Z"));
    }

    @Test
    void confirmed_showsInMyRegistrations_withoutPaymentBlock() throws Exception {
        webhook(payload(1, PRICE, anCode), KEY).andExpect(status().isOk());

        asUser(get("/api/registrations/me"), null, anToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("CONFIRMED"))
                .andExpect(jsonPath("$[0].payment").doesNotExist())
                // Đã trả tiền thì không tự hủy được (18.1)
                .andExpect(jsonPath("$[0].cancellable").value(false));
    }

    @Test
    void codeInsideBankText_lowercase_stillConfirms() throws Exception {
        // App ngân hàng hay chèn chữ trước/sau và có app đổi hết sang chữ thường
        String content = "MBVCB.8812345.012345." + anCode.toLowerCase() + ".CT tu 0123 NGUYEN VAN AN toi 0987";
        webhook(payload(1, PRICE, content), KEY).andExpect(status().isOk());

        assertThat(statusOf(anRegistrationId)).isEqualTo(RegistrationStatus.CONFIRMED);
        assertThat(onlyTransaction().getPaymentCode()).isEqualTo(anCode);
    }

    @Test
    void overpaid_confirms_andRecordsOverpaid() throws Exception {
        webhook(payload(1, 60_000, anCode), KEY).andExpect(status().isOk());

        assertThat(statusOf(anRegistrationId)).isEqualTo(RegistrationStatus.CONFIRMED);
        assertThat(onlyTransaction().getOutcome()).isEqualTo(PaymentOutcome.OVERPAID);
    }

    @Test
    void pastDeadline_butStillPending_confirms() throws Exception {
        // Hạn giữ chỗ 10:15, tiền về 10:40 nhưng job hết hạn (18.3) chưa chạy: chỗ chưa nhả -> vẫn nhận (chốt 02/12)
        setNow("2026-11-26T10:40");
        webhook(payload(1, PRICE, anCode), KEY).andExpect(status().isOk());

        assertThat(statusOf(anRegistrationId)).isEqualTo(RegistrationStatus.CONFIRMED);
        assertThat(onlyTransaction().getOutcome()).isEqualTo(PaymentOutcome.MATCHED);
    }

    // ---------- Không khớp: vẫn trả success, ghi lại cho HR đối soát ----------

    @Test
    void underpaid_staysPending_andRecordsUnderpaid() throws Exception {
        webhook(payload(1, 40_000, anCode), KEY)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        assertThat(statusOf(anRegistrationId)).isEqualTo(RegistrationStatus.PENDING_PAYMENT);
        PaymentTransaction tx = onlyTransaction();
        assertThat(tx.getOutcome()).isEqualTo(PaymentOutcome.UNDERPAID);
        assertThat(registrationIdOf(tx)).isEqualTo(anRegistrationId);
    }

    @Test
    void noCodeInContent_recordsNoCode() throws Exception {
        webhook(payload(1, PRICE, "NGUYEN VAN AN chuyen tien ve su kien"), KEY).andExpect(status().isOk());

        assertThat(statusOf(anRegistrationId)).isEqualTo(RegistrationStatus.PENDING_PAYMENT);
        PaymentTransaction tx = onlyTransaction();
        assertThat(tx.getOutcome()).isEqualTo(PaymentOutcome.NO_CODE);
        assertThat(tx.getPaymentCode()).isNull();
        assertThat(tx.getRegistration()).isNull();
    }

    @Test
    void nullContent_recordsNoCode() throws Exception {
        webhook("""
                {"id": 1, "transferType": "in", "transferAmount": 50000, "content": null}
                """, KEY).andExpect(status().isOk());

        assertThat(onlyTransaction().getOutcome()).isEqualTo(PaymentOutcome.NO_CODE);
    }

    @Test
    void unknownCode_recordsUnknownCode() throws Exception {
        // Đúng định dạng nhưng không phải mã của ai (gõ nhầm 1 ký tự)
        String typo = anCode.endsWith("A") ? anCode.substring(0, 10) + "B" : anCode.substring(0, 10) + "A";
        webhook(payload(1, PRICE, typo), KEY).andExpect(status().isOk());

        assertThat(statusOf(anRegistrationId)).isEqualTo(RegistrationStatus.PENDING_PAYMENT);
        PaymentTransaction tx = onlyTransaction();
        assertThat(tx.getOutcome()).isEqualTo(PaymentOutcome.UNKNOWN_CODE);
        assertThat(tx.getPaymentCode()).isEqualTo(typo);
        assertThat(tx.getRegistration()).isNull();
    }

    @Test
    void expiredRegistration_lateMoney_staysExpired_recordsNotPending() throws Exception {
        // Đã hết hạn giữ chỗ (chỗ có thể đã nhường người khác) -> không tự xác nhận (chốt 01/12)
        setRegistrationStatus(anRegistrationId, RegistrationStatus.EXPIRED);

        webhook(payload(1, PRICE, anCode), KEY).andExpect(status().isOk());

        assertThat(statusOf(anRegistrationId)).isEqualTo(RegistrationStatus.EXPIRED);
        PaymentTransaction tx = onlyTransaction();
        assertThat(tx.getOutcome()).isEqualTo(PaymentOutcome.NOT_PENDING);
        assertThat(registrationIdOf(tx)).isEqualTo(anRegistrationId);
    }

    @Test
    void cancelledRegistration_recordsNotPending() throws Exception {
        asUser(post("/api/registrations/" + anRegistrationId + "/cancel"), null, anToken)
                .andExpect(status().isOk());

        webhook(payload(1, PRICE, anCode), KEY).andExpect(status().isOk());

        assertThat(statusOf(anRegistrationId)).isEqualTo(RegistrationStatus.CANCELLED);
        assertThat(onlyTransaction().getOutcome()).isEqualTo(PaymentOutcome.NOT_PENDING);
    }

    @Test
    void paidTwice_secondTransfer_recordsNotPending() throws Exception {
        // Bấm chuyển 2 lần = 2 giao dịch KHÁC id: lần 2 là tiền thừa cần hoàn
        webhook(payload(1, PRICE, anCode), KEY).andExpect(status().isOk());
        webhook(payload(2, PRICE, anCode), KEY).andExpect(status().isOk());

        assertThat(statusOf(anRegistrationId)).isEqualTo(RegistrationStatus.CONFIRMED);
        assertThat(transactions()).extracting(PaymentTransaction::getOutcome)
                .containsExactly(PaymentOutcome.MATCHED, PaymentOutcome.NOT_PENDING);
    }

    @Test
    void outgoingTransfer_isIgnored() throws Exception {
        webhook(payload(1, PRICE, anCode, "out"), KEY)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        assertThat(statusOf(anRegistrationId)).isEqualTo(RegistrationStatus.PENDING_PAYMENT);
        assertThat(transactions()).isEmpty();
    }

    // ---------- Gửi trùng ----------

    @Test
    void duplicate_sameIdTwice_processedOnce_bothSuccess() throws Exception {
        webhook(payload(92704, PRICE, anCode), KEY).andExpect(status().isOk());
        webhook(payload(92704, PRICE, anCode), KEY)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        assertThat(statusOf(anRegistrationId)).isEqualTo(RegistrationStatus.CONFIRMED);
        assertThat(onlyTransaction().getOutcome()).isEqualTo(PaymentOutcome.MATCHED);
    }

    @Test
    void duplicate_ofUnmatchedTransaction_processedOnce() throws Exception {
        webhook(payload(5, PRICE, "khong co ma"), KEY).andExpect(status().isOk());
        webhook(payload(5, PRICE, "khong co ma"), KEY).andExpect(status().isOk());

        assertThat(onlyTransaction().getOutcome()).isEqualTo(PaymentOutcome.NO_CODE);
    }

    // ---------- Gửi đồng thời (gọi thẳng service trên nhiều luồng) ----------

    @Test
    void race_sameIdTwiceAtOnce_recordedOnce_noError() throws Exception {
        SepayWebhookRequest request = request(92704, PRICE, anCode);

        List<Boolean> results = race(List.of(
                () -> { paymentWebhookService.handle(request); return null; },
                () -> { paymentWebhookService.handle(request); return null; }));

        // Không lần nào lỗi (lỗi 500 thì SePay ghi "thất bại"), chỉ một dòng giao dịch
        assertThat(results).containsOnly(true);
        assertThat(statusOf(anRegistrationId)).isEqualTo(RegistrationStatus.CONFIRMED);
        assertThat(onlyTransaction().getOutcome()).isEqualTo(PaymentOutcome.MATCHED);
    }

    @Test
    void race_sameUnmatchedIdTwiceAtOnce_recordedOnce_noError() throws Exception {
        SepayWebhookRequest request = request(7, PRICE, "khong co ma");

        List<Boolean> results = race(List.of(
                () -> { paymentWebhookService.handle(request); return null; },
                () -> { paymentWebhookService.handle(request); return null; }));

        assertThat(results).containsOnly(true);
        assertThat(onlyTransaction().getOutcome()).isEqualTo(PaymentOutcome.NO_CODE);
    }

    @Test
    void race_cancelVsPayment_neverCancelsAPaidTicket() throws Exception {
        // Member bấm Hủy đúng lúc tiền về. Chỉ có 2 kết cục đúng:
        //  (a) hủy trước: CANCELLED, giao dịch NOT_PENDING (tiền vào đối soát để hoàn)
        //  (b) tiền trước: CONFIRMED, giao dịch MATCHED, hủy bị 409 PAID_CANNOT_CANCEL
        // Sai (lost update): giao dịch MATCHED mà đăng ký CANCELLED = đã thu tiền nhưng mất vé.
        // Lặp nhiều vòng vì 2 luồng phải chen nhau đúng khoảnh khắc mới lộ lỗi
        for (int round = 0; round < 15; round++) {
            long event = publishedPaidEvent();
            String body = register(event, anToken).andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();
            long registrationId = ((Number) JsonPath.read(body, "$.id")).longValue();
            String code = JsonPath.read(body, "$.payment.paymentCode");
            long txId = 1000 + round;
            SepayWebhookRequest request = request(txId, PRICE, code);

            List<Boolean> results = race(List.of(
                    () -> registrationService.cancel("an@feveid.test", registrationId),
                    () -> { paymentWebhookService.handle(request); return null; }));

            boolean cancelSucceeded = results.get(0);
            PaymentOutcome outcome = paymentTransactionRepository.findAllByOrderByIdAsc().stream()
                    .filter(tx -> tx.getProviderTxId() == txId)
                    .findFirst().orElseThrow().getOutcome();
            RegistrationStatus finalStatus = statusOf(registrationId);
            if (cancelSucceeded) {
                assertThat(finalStatus).as("vòng %d", round).isEqualTo(RegistrationStatus.CANCELLED);
                assertThat(outcome).as("vòng %d", round).isEqualTo(PaymentOutcome.NOT_PENDING);
            } else {
                assertThat(finalStatus).as("vòng %d", round).isEqualTo(RegistrationStatus.CONFIRMED);
                assertThat(outcome).as("vòng %d", round).isEqualTo(PaymentOutcome.MATCHED);
            }
        }
    }

    // ---------- Hỗ trợ ----------

    private ResultActions webhook(String json, String authorization) throws Exception {
        return mockMvc.perform(post(WEBHOOK)
                .header("Authorization", authorization)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private static String payload(long id, long amount, String content) {
        return payload(id, amount, content, "in");
    }

    // Đúng dạng SePay gửi (docs.sepay.vn/tich-hop-webhooks.html), kể cả các field mình không dùng
    private static String payload(long id, long amount, String content, String transferType) {
        return """
                {"id": %d, "gateway": "MBBank", "transactionDate": "2026-11-26 10:05:00",
                 "accountNumber": "0123456789", "subAccount": "", "code": null, "content": "%s",
                 "transferType": "%s", "description": "BankAPINotify %s", "transferAmount": %d,
                 "accumulated": 9000000, "referenceCode": "FT2633012345"}
                """.formatted(id, content, transferType, content, amount);
    }

    private static SepayWebhookRequest request(long id, long amount, String content) {
        return new SepayWebhookRequest(id, "MBBank", "2026-11-26 10:05:00", "0123456789", null, content,
                "in", amount, "FT2633012345");
    }

    private List<PaymentTransaction> transactions() {
        return paymentTransactionRepository.findAllByOrderByIdAsc();
    }

    private PaymentTransaction onlyTransaction() {
        List<PaymentTransaction> all = transactions();
        assertThat(all).hasSize(1);
        return all.getFirst();
    }

    // registration là LAZY và test không nằm trong transaction -> đọc thẳng cột
    private Long registrationIdOf(PaymentTransaction tx) {
        return jdbcTemplate.queryForObject("SELECT registration_id FROM payment_transactions WHERE id = ?",
                Long.class, tx.getId());
    }

    private RegistrationStatus statusOf(long registrationId) {
        return registrationRepository.findById(registrationId).orElseThrow().getStatus();
    }

    private void setRegistrationStatus(long registrationId, RegistrationStatus status) {
        jdbcTemplate.update("UPDATE registrations SET status = ? WHERE id = ?", status.name(), registrationId);
    }

    // Chạy các việc cùng lúc (súng lệnh CountDownLatch như RedemptionTest). true = xong, false = bị 409.
    // Lỗi khác (vd vi phạm unique -> 500) làm test đỏ ngay ở future.get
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

    // Sự kiện 50.000đ, mở đăng ký 25/11 -> 04/12, diễn ra 05/12. Xong thì đồng hồ ở 26/11 10:00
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

    private ResultActions register(long eventId, String token) throws Exception {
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
