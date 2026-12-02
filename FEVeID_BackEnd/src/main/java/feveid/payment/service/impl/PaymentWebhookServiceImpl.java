package feveid.payment.service.impl;

import feveid.common.config.TimeConfig;
import feveid.payment.PaymentCodes;
import feveid.payment.dto.SepayWebhookRequest;
import feveid.payment.enums.PaymentOutcome;
import feveid.payment.events.RegistrationPaidEvent;
import feveid.payment.repository.PaymentTransactionRepository;
import feveid.payment.service.PaymentWebhookService;
import feveid.registration.entity.Registration;
import feveid.registration.enums.RegistrationStatus;
import feveid.registration.repository.RegistrationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Optional;

// Bài 18.2: SePay báo có tiền vào -> tìm đăng ký theo mã trong nội dung -> xác nhận hoặc để HR đối soát
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentWebhookServiceImpl implements PaymentWebhookService {
    private static final DateTimeFormatter SEPAY_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final PaymentTransactionRepository paymentTransactionRepository;
    private final RegistrationRepository registrationRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    // TODO (chủ dự án viết, Bài 18.2). Mỗi nhánh kết thúc bằng record(...) rồi return; KHÔNG ném exception
    // (giao dịch không khớp vẫn là giao dịch thật, phải ghi lại cho HR đối soát):
    //  1. Không phải tiền vào (!request.isIncoming()) -> return, không ghi gì
    //  2. Đã xử lý id này rồi (paymentTransactionRepository.existsByProviderTxId) -> return
    //  3. Tìm mã trong nội dung: PaymentCodes.findIn(request.content()). Không có -> NO_CODE
    //  4. Tìm đăng ký theo mã VÀ KHÓA dòng: registrationRepository.findByPaymentCodeForUpdate(...).
    //     Không có -> UNKNOWN_CODE
    //  5. Đăng ký không còn PENDING_PAYMENT (hết hạn / đã hủy / đã trả bằng giao dịch khác) -> NOT_PENDING.
    //     Chỉ xét trạng thái, KHÔNG so payment_expires_at với giờ hiện tại (chốt 02/12: quá hạn mà job 18.3
    //     chưa chạy thì chỗ vẫn đang giữ -> vẫn nhận)
    //  6. request.transferAmount() < registration.getAmount() -> UNDERPAID (đăng ký giữ nguyên)
    //  7. Còn lại: đăng ký -> CONFIRMED; ghi OVERPAID nếu chuyển thừa, MATCHED nếu đúng số tiền
    // Gợi ý: record(request, mã hoặc null, đăng ký hoặc null, outcome). Đổi trạng thái entity đang được quản lý
    // (managed) là đủ, Hibernate tự UPDATE lúc commit; không cần save()
    @Override
    @Transactional
    public void handle(SepayWebhookRequest request) {
        // 1. Tiền ra (CLB chuyển đi): không liên quan vé
        if (!request.isIncoming()) {
            return;
        }
        // 2. Gửi lại giao dịch đã xử lý (SePay gửi lại / HR bấm gửi lại) -> không làm gì
        if (paymentTransactionRepository.existsByProviderTxId((request.id()))) {
            return;
        }
        // 3. Nội dung không có mã
        Optional<String> code = PaymentCodes.findIn(request.content());
        if (code.isEmpty()) {
            record(request, null, null, PaymentOutcome.NO_CODE);
            return;
        }
        // 4. Mã không trỏ tới đăng ký nào. Tìm và khóa dòng đăng ký: cancel() khóa cùng dòng này
        Optional<Registration> found = registrationRepository.findByPaymentCodeForUpdate(code.get());
        if (found.isEmpty()) {
            record(request, code.get(), null, PaymentOutcome.UNKNOWN_CODE);
            return;
        }
        Registration registration = found.get();
        // 5. Không còn chờ thanh toán: thanh toán hết hạn / đã hủy / đã trả bằng giao dịch khác.
        // Quá hạn mà job 18.3 chưa chuyển EXPIRED thì vẫn PENDING -> vẫn nhận
        if (registration.getStatus() != RegistrationStatus.PENDING_PAYMENT) {
            record(request, code.get(), registration, PaymentOutcome.NOT_PENDING);
            return;
        }
        // 6. Chuyển thiếu: giữ PENDING_PAYMENT
        long expected = registration.getAmount();
        if (request.transferAmount() < expected) {
            record(request, code.get(), registration, PaymentOutcome.UNDERPAID);
            return;
        }
        // 7. Đủ hoặc thừa, thừa thì HR chuyển lại phần thừa
        // Entity đang managed nên Hibernate tự UPDATE lúc commit, không cần save()
        registration.setStatus(RegistrationStatus.CONFIRMED);
        record(request, code.get(), registration,
                request.transferAmount() > expected ? PaymentOutcome.OVERPAID :
                        PaymentOutcome.MATCHED);
        // Email xác nhận (Bài 18.4): người nghe chạy sau commit, rollback thì không gửi
        eventPublisher.publishEvent(new RegistrationPaidEvent(registration.getId(), request.transferAmount()));
    }

    // Ghi giao dịch kèm kết quả. Trùng id (2 lần gửi tới cùng lúc, đều qua bước 2) thì câu INSERT của lần sau
    // đợi lần trước commit rồi bỏ qua. Lần sau cũng không đổi được đăng ký: nó phải đợi khóa dòng đăng ký ở
    // bước 4, tới lượt thì đăng ký đã CONFIRMED -> NOT_PENDING
    private void record(SepayWebhookRequest request, String paymentCode, Registration registration,
                        PaymentOutcome outcome) {
        int inserted = paymentTransactionRepository.insertIfAbsent(
                request.id(), request.transferAmount(), request.content(),
                clip(request.gateway(), 50), clip(request.accountNumber(), 30), clip(request.referenceCode(), 100),
                parseTransactionDate(request.transactionDate()), clock.instant(),
                paymentCode, registration == null ? null : registration.getId(), outcome.name());
        if (inserted == 0) {
            log.info("Webhook SePay: giao dịch {} đã được xử lý bởi lần gửi khác, bỏ qua", request.id());
            return;
        }
        log.info("Webhook SePay: giao dịch {} ({} đ, mã {}) -> {}", request.id(), request.transferAmount(),
                paymentCode, outcome);
    }

    // Giờ VN không kèm múi giờ. Đọc không được thì để NULL: không vì giờ sai định dạng mà bỏ mất giao dịch
    private static Instant parseTransactionDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(value.trim(), SEPAY_DATE).atZone(TimeConfig.CLUB_ZONE).toInstant();
        } catch (DateTimeParseException e) {
            log.warn("Webhook SePay: không đọc được transactionDate '{}'", value);
            return null;
        }
    }

    // Cột có giới hạn độ dài: chuỗi lạ dài quá thì cắt, không để lỗi DB làm mất giao dịch
    private static String clip(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }
}
