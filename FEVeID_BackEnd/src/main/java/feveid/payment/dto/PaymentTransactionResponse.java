package feveid.payment.dto;

import feveid.payment.entity.PaymentTransaction;
import feveid.payment.enums.PaymentOutcome;
import feveid.payment.enums.PaymentResolution;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

// Một dòng trên trang đối soát (Bài 18.4): giao dịch như ngân hàng báo + kết quả tự động + cách HR đã xử lý
public record PaymentTransactionResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long id,
        // Mã giao dịch bên SePay, để tra cứu trên trang quản lý SePay khi cần
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long providerTxId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long amount,
        String content,
        String gateway,
        String referenceCode,
        // Giờ ngân hàng ghi nhận; null nếu SePay gửi sai định dạng
        Instant transferredAt,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant receivedAt,
        // Mã FEV... tìm được trong nội dung; null = không có mã
        String paymentCode,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) PaymentOutcome outcome,
        // Đăng ký mà mã trong nội dung trỏ tới; null với NO_CODE / UNKNOWN_CODE
        PaymentRegistrationSummary registration,
        // true = đang nằm trong danh sách "Cần xử lý"
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean needsReview,
        // ---- Đã xử lý (cùng null nếu chưa) ----
        PaymentResolution resolution,
        String resolutionNote,
        // Đăng ký được xác nhận bằng tiền này (chỉ khi resolution = CONFIRMED_REGISTRATION)
        PaymentRegistrationSummary resolvedRegistration,
        Instant resolvedAt,
        String resolvedByName
) {
    public static PaymentTransactionResponse from(PaymentTransaction tx) {
        return new PaymentTransactionResponse(
                tx.getId(), tx.getProviderTxId(), tx.getAmount(), tx.getContent(), tx.getGateway(),
                tx.getReferenceCode(), tx.getTransferredAt(), tx.getReceivedAt(), tx.getPaymentCode(),
                tx.getOutcome(), PaymentRegistrationSummary.from(tx.getRegistration()), tx.needsReview(),
                tx.getResolution(), tx.getResolutionNote(),
                PaymentRegistrationSummary.from(tx.getResolvedRegistration()), tx.getResolvedAt(),
                tx.getResolvedBy() == null ? null : tx.getResolvedBy().getFullName());
    }
}
