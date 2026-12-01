package feveid.notification.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

// Một trang hộp thư + tổng số để frontend phân trang. Không trả thẳng Page của Spring
// (JSON của nó có nhiều trường thừa và đổi theo phiên bản)
public record NotificationPageResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<NotificationResponse> content,
        // Số trang bắt đầu từ 0
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int page,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int size,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long totalElements,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int totalPages
) {
}
