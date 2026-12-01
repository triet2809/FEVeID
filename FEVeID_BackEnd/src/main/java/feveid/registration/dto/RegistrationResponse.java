package feveid.registration.dto;

import feveid.payment.config.PaymentSettings;
import feveid.payment.dto.PaymentInstructions;
import feveid.registration.entity.Registration;
import feveid.registration.enums.RegistrationStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

public record RegistrationResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long eventId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String eventName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) RegistrationStatus status,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,
        Instant cancelledAt,
        // Giá vé lúc đăng ký; null = sự kiện miễn phí
        Long amount,
        // Chỉ có khi đang PENDING_PAYMENT: số TK, số tiền, mã, ảnh QR để chuyển khoản
        PaymentInstructions payment
) {
    public static RegistrationResponse from(Registration registration, PaymentSettings paymentSettings) {
        return new RegistrationResponse(
                registration.getId(),
                registration.getEvent().getId(),
                registration.getEvent().getName(),
                registration.getStatus(),
                registration.getCreatedAt(),
                registration.getCancelledAt(),
                registration.getAmount(),
                registration.getStatus() == RegistrationStatus.PENDING_PAYMENT
                        ? PaymentInstructions.of(registration, paymentSettings) : null
        );
    }
}
