package feveid.payment.service.impl;

import feveid.common.exception.BadRequestException;
import feveid.common.exception.ConflictException;
import feveid.common.exception.NotFoundException;
import feveid.member.entity.Member;
import feveid.member.repository.MemberRepository;
import feveid.payment.PaymentCodes;
import feveid.payment.dto.PaymentTransactionPageResponse;
import feveid.payment.dto.PaymentTransactionResponse;
import feveid.payment.dto.ResolvePaymentRequest;
import feveid.payment.entity.PaymentTransaction;
import feveid.payment.enums.PaymentResolution;
import feveid.payment.enums.PaymentTransactionFilter;
import feveid.payment.events.RegistrationPaidEvent;
import feveid.payment.repository.PaymentTransactionRepository;
import feveid.payment.service.PaymentReconciliationService;
import feveid.registration.entity.Registration;
import feveid.registration.enums.RegistrationStatus;
import feveid.registration.repository.RegistrationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentReconciliationServiceImpl implements PaymentReconciliationService {
    public static final String TRANSACTION_NOT_FOUND = "Không tìm thấy giao dịch";
    public static final String NOT_REVIEWABLE = "Giao dịch đã khớp đúng số tiền, không cần đối soát";
    public static final String ALREADY_RESOLVED = "Giao dịch này đã được xử lý";
    public static final String CODE_REQUIRED = "Nhập mã thanh toán của đăng ký cần xác nhận";
    public static final String CODE_NOT_ALLOWED = "Chỉ nhập mã thanh toán khi chọn xác nhận đăng ký";
    public static final String INVALID_CODE = "Mã thanh toán không đúng định dạng (FEV + 8 ký tự)";
    public static final String REGISTRATION_NOT_FOUND = "Không tìm thấy đăng ký có mã thanh toán này";
    public static final String REGISTRATION_NOT_PENDING = "Đăng ký này không còn chờ thanh toán (đã xác nhận, "
            + "hết hạn hoặc đã hủy). Tiền về muộn thì nhờ người đó đăng ký lại rồi dùng mã mới";

    private static final int MAX_PAGE_SIZE = 100;
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("receivedAt"), Sort.Order.desc("id"));

    private final PaymentTransactionRepository paymentTransactionRepository;
    private final RegistrationRepository registrationRepository;
    private final MemberRepository memberRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public PaymentTransactionPageResponse getTransactions(PaymentTransactionFilter filter, int page, int size) {
        PageRequest pageRequest = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                NEWEST_FIRST);
        Page<PaymentTransaction> result = switch (filter) {
            case NEEDS_REVIEW -> paymentTransactionRepository.findNeedsReview(pageRequest);
            case RESOLVED -> paymentTransactionRepository.findResolved(pageRequest);
            case ALL -> paymentTransactionRepository.findAllWithDetails(pageRequest);
        };
        return new PaymentTransactionPageResponse(
                result.getContent().stream().map(PaymentTransactionResponse::from).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    // Thứ tự khóa: dòng giao dịch rồi mới tới dòng đăng ký. Webhook chỉ khóa đăng ký (giao dịch nó ghi là dòng mới)
    // nên hai bên không thể khóa chéo nhau (deadlock)
    @Override
    @Transactional
    public PaymentTransactionResponse resolve(String staffEmail, Long transactionId, ResolvePaymentRequest request) {
        boolean confirming = request.resolution() == PaymentResolution.CONFIRMED_REGISTRATION;
        String rawCode = request.paymentCode() == null || request.paymentCode().isBlank() ? null
                : request.paymentCode();
        // Kiểm tra dữ liệu gửi lên trước khi đụng DB
        if (confirming && rawCode == null) {
            throw new BadRequestException(CODE_REQUIRED);
        }
        if (!confirming && rawCode != null) {
            throw new BadRequestException(CODE_NOT_ALLOWED);
        }

        // Khóa giao dịch: hai HR bấm cùng lúc thì người sau đợi, đọc lại thấy đã xử lý -> 409
        PaymentTransaction tx = paymentTransactionRepository.findByIdForUpdate(transactionId)
                .orElseThrow(() -> new NotFoundException(TRANSACTION_NOT_FOUND));
        if (!tx.getOutcome().needsReview()) {
            throw new ConflictException(NOT_REVIEWABLE);
        }
        if (tx.getResolution() != null) {
            throw new ConflictException(ALREADY_RESOLVED);
        }

        Registration confirmed = null;
        if (confirming) {
            confirmed = confirmRegistration(rawCode);
        }
        Member staff = memberRepository.findByAccountEmail(staffEmail)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy hồ sơ thành viên"));
        tx.setResolution(request.resolution());
        tx.setResolutionNote(request.note().trim());
        tx.setResolvedRegistration(confirmed);
        tx.setResolvedAt(clock.instant());
        tx.setResolvedBy(staff);

        if (confirmed != null) {
            // Cùng sự kiện với webhook tự khớp -> cùng một email xác nhận, gửi sau khi commit
            eventPublisher.publishEvent(new RegistrationPaidEvent(confirmed.getId(), tx.getAmount()));
        }
        log.info("Đối soát: giao dịch {} ({} đ) -> {} bởi {}", tx.getProviderTxId(), tx.getAmount(),
                request.resolution(), staffEmail);
        return PaymentTransactionResponse.from(tx);
    }

    // Xác nhận tay một đăng ký đang chờ thanh toán. Số tiền KHÔNG được so ở đây: HR có thể gộp 2 lần chuyển thiếu,
    // hoặc CLB chấp nhận thiếu vài nghìn; ghi chú bắt buộc là chỗ giải thích. Trang đối soát cảnh báo khi lệch tiền
    private Registration confirmRegistration(String rawCode) {
        String code = PaymentCodes.findIn(rawCode).orElseThrow(() -> new BadRequestException(INVALID_CODE));
        // Khóa cùng dòng với webhook, cancel() và câu UPDATE của job hết hạn: bên nào tới sau thì đợi rồi đọc lại
        Registration registration = registrationRepository.findByPaymentCodeForUpdate(code)
                .orElseThrow(() -> new NotFoundException(REGISTRATION_NOT_FOUND));
        if (registration.getStatus() != RegistrationStatus.PENDING_PAYMENT) {
            throw new ConflictException(REGISTRATION_NOT_PENDING);
        }
        registration.setStatus(RegistrationStatus.CONFIRMED);
        return registration;
    }
}
