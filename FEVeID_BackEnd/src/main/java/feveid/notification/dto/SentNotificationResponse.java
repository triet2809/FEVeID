package feveid.notification.dto;

import feveid.notification.entity.Notification;
import feveid.notification.enums.NotificationCategory;
import feveid.notification.enums.NotificationScope;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

// Thông báo từ phía người đăng: thêm số người nhận và số người đã đọc
public record SentNotificationResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) NotificationScope scope,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) NotificationCategory category,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String title,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String body,
        String link,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean important,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt,
        // Người đăng (luôn có: thông báo hệ thống không nằm trong danh sách này)
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String createdByName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<String> departmentNames,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long recipientCount,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long readCount
) {
    public static SentNotificationResponse from(Notification n, List<String> departmentNames,
                                                long recipientCount, long readCount) {
        return new SentNotificationResponse(
                n.getId(), n.getScope(), n.getCategory(), n.getTitle(), n.getBody(), n.getLink(), n.isImportant(),
                n.getCreatedAt(), n.getUpdatedAt(), n.getCreatedBy().getFullName(),
                departmentNames, recipientCount, readCount);
    }
}
