package feveid.payment.dto;

import feveid.payment.config.PaymentSettings;
import feveid.registration.entity.Registration;
import io.swagger.v3.oas.annotations.media.Schema;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

// Thông tin để chuyển khoản cho một đăng ký đang chờ thanh toán (requirements 12.2: "hiển thị mã QR thanh toán")
@Schema(name = "PaymentInstructions")
public record PaymentInstructions(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long amount,
        // Nội dung chuyển khoản bắt buộc phải có mã này
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String paymentCode,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant expiresAt,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String bank,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String accountNumber,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String accountName,
        // Ảnh QR chuẩn VietQR do SePay vẽ sẵn: quét bằng app ngân hàng là điền đủ số TK, số tiền, nội dung
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String qrImageUrl
) {
    // Chỉ gọi khi registration.isPaid()
    public static PaymentInstructions of(Registration registration, PaymentSettings settings) {
        String qr = "https://qr.sepay.vn/img?acc=" + encode(settings.getAccountNumber())
                + "&bank=" + encode(settings.getBank())
                + "&amount=" + registration.getAmount()
                + "&des=" + encode(registration.getPaymentCode());
        return new PaymentInstructions(
                registration.getAmount(),
                registration.getPaymentCode(),
                registration.getPaymentExpiresAt(),
                settings.getBank(),
                settings.getAccountNumber(),
                settings.getAccountName(),
                qr);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
