package feveid.payment.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

// Một trang danh sách giao dịch + tổng số để frontend phân trang (cùng dạng NotificationPageResponse)
public record PaymentTransactionPageResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<PaymentTransactionResponse> content,
        // Số trang bắt đầu từ 0
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int page,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int size,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long totalElements,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int totalPages
) {
}
