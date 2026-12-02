package feveid.payment.controller;

import feveid.payment.dto.PaymentTransactionPageResponse;
import feveid.payment.dto.PaymentTransactionResponse;
import feveid.payment.dto.ResolvePaymentRequest;
import feveid.payment.enums.PaymentTransactionFilter;
import feveid.payment.service.PaymentReconciliationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments/transactions")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('HR', 'PRESIDENT')")
@Tag(name = "Payment", description = "Đối soát giao dịch chuyển khoản (requirements.md 12.2)")
public class PaymentReconciliationController {
    private final PaymentReconciliationService paymentReconciliationService;

    @GetMapping
    @Operation(summary = "Danh sách giao dịch tiền vào",
            description = "Mới nhận trước. filter: NEEDS_REVIEW (mặc định: chưa xử lý, không phải MATCHED), "
                    + "RESOLVED, ALL. page bắt đầu từ 0, size tối đa 100")
    public ResponseEntity<PaymentTransactionPageResponse> getTransactions(
            @RequestParam(defaultValue = "NEEDS_REVIEW") PaymentTransactionFilter filter,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(paymentReconciliationService.getTransactions(filter, page, size));
    }

    @PostMapping("/{id}/resolve")
    @Operation(summary = "Ghi lại cách xử lý một giao dịch cần đối soát",
            description = "CONFIRMED_REGISTRATION cần paymentCode của một đăng ký đang chờ thanh toán (đăng ký đó "
                    + "chuyển sang CONFIRMED và nhận email xác nhận). 409 nếu giao dịch là MATCHED, đã xử lý, "
                    + "hoặc đăng ký không còn chờ thanh toán")
    public ResponseEntity<PaymentTransactionResponse> resolve(Authentication authentication,
                                                              @PathVariable Long id,
                                                              @Valid @RequestBody ResolvePaymentRequest request) {
        return ResponseEntity.ok(paymentReconciliationService.resolve(authentication.getName(), id, request));
    }
}
