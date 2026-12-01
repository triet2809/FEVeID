package feveid.notification.dto;

import feveid.notification.entity.Notification;
import feveid.notification.entity.NotificationRecipient;
import feveid.notification.enums.NotificationCategory;
import feveid.notification.enums.NotificationScope;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

// Một thông báo trong hộp thư của người đang đăng nhập (kèm trạng thái đã đọc của riêng họ)
public record NotificationResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) NotificationScope scope,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) NotificationCategory category,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String title,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String body,
        // Đường dẫn nội bộ; null = không có
        String link,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean important,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,
        // null = hệ thống tự gửi
        String createdByName,
        // Các ban được nhắm tới (rỗng khi không phải thông báo theo ban)
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<String> departmentNames,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean read,
        // null = chưa đọc
        Instant readAt
) {
    public static NotificationResponse from(NotificationRecipient recipient, List<String> departmentNames) {
        Notification n = recipient.getNotification();
        return new NotificationResponse(
                n.getId(), n.getScope(), n.getCategory(), n.getTitle(), n.getBody(), n.getLink(), n.isImportant(),
                n.getCreatedAt(),
                n.getCreatedBy() == null ? null : n.getCreatedBy().getFullName(),
                departmentNames,
                recipient.isRead(),
                recipient.getReadAt());
    }
}
