package feveid.payment.dto;

import feveid.member.entity.Member;
import feveid.registration.entity.Registration;
import feveid.registration.enums.RegistrationStatus;
import io.swagger.v3.oas.annotations.media.Schema;

// Đăng ký gắn với một giao dịch, đủ để HR đối chiếu trên trang đối soát mà không phải mở trang sự kiện
public record PaymentRegistrationSummary(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long eventId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String eventName,
        // true = thành viên CLB, false = khách
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean member,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String fullName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String email,
        String phone,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) RegistrationStatus status,
        // Giá vé lúc đăng ký (số tiền đúng phải chuyển)
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long amount,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String paymentCode
) {
    // null vào -> null ra: giao dịch NO_CODE / UNKNOWN_CODE không có đăng ký
    public static PaymentRegistrationSummary from(Registration registration) {
        if (registration == null) {
            return null;
        }
        Member member = registration.getMember();
        return new PaymentRegistrationSummary(
                registration.getId(), registration.getEvent().getId(), registration.getEvent().getName(),
                member != null,
                member != null ? member.getFullName() : registration.getGuestName(),
                member != null ? member.getAccount().getEmail() : registration.getGuestEmail(),
                member != null ? member.getPhone() : registration.getGuestPhone(),
                registration.getStatus(), registration.getAmount(), registration.getPaymentCode());
    }
}
