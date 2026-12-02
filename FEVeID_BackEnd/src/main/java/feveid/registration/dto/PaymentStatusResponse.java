package feveid.registration.dto;

import feveid.registration.entity.Registration;
import feveid.registration.enums.RegistrationStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

// Khách đang ở màn hình QR hỏi "đã nhận tiền chưa" (Bài 18.5). Ai có mã cũng hỏi được nên CHỈ trả trạng thái,
// không có tên/email/số tiền của người đăng ký
public record PaymentStatusResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) RegistrationStatus status,
        // Hạn giữ chỗ, chỉ có khi còn PENDING_PAYMENT
        Instant expiresAt
) {
    public static PaymentStatusResponse from(Registration registration) {
        boolean pending = registration.getStatus() == RegistrationStatus.PENDING_PAYMENT;
        return new PaymentStatusResponse(registration.getStatus(),
                pending ? registration.getPaymentExpiresAt() : null);
    }
}
