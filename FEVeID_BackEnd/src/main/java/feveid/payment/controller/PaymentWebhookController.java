package feveid.payment.controller;

import feveid.payment.dto.SepayWebhookRequest;
import feveid.payment.service.PaymentWebhookService;
import feveid.payment.service.SepayWebhookAuth;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

// SePay gọi vào đây mỗi khi tài khoản nhận tiền có biến động (Bài 18.2, requirements.md 12.1).
// Mở công khai trong SecurityConfig; tự kiểm tra khóa bí mật ở header thay cho đăng nhập.
// @Hidden: không đưa vào OpenAPI vì frontend không bao giờ gọi
@Slf4j
@Hidden
@RestController
@RequestMapping("/api/payments/sepay")
@RequiredArgsConstructor
public class PaymentWebhookController {
    private final SepayWebhookAuth sepayWebhookAuth;
    private final PaymentWebhookService paymentWebhookService;

    // SePay coi là thành công khi: HTTP 200/201 + body {"success": true} + trả lời trong 30 giây.
    // Giao dịch không khớp đăng ký nào (thiếu tiền, không mã, trả muộn...) VẪN trả success: đã ghi lại để HR
    // đối soát, gửi lại bao nhiêu lần kết quả cũng thế. Chỉ sai khóa mới trả lỗi
    @PostMapping("/webhook")
    public ResponseEntity<Map<String, Boolean>> receive(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Valid @RequestBody SepayWebhookRequest request) {
        if (!sepayWebhookAuth.isValid(authorization)) {
            log.warn("Webhook SePay: sai khóa, bỏ qua giao dịch {}", request.id());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success", false));
        }
        paymentWebhookService.handle(request);
        return ResponseEntity.ok(Map.of("success", true));
    }
}
