package feveid.notification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Sửa thông báo đã đăng: chỉ nội dung, KHÔNG đổi người nhận (đã chốt lúc gửi)
public record UpdateNotificationRequest(
        @NotBlank(message = "Nhập tiêu đề")
        @Size(max = 200, message = "Tiêu đề tối đa 200 ký tự")
        String title,

        @NotBlank(message = "Nhập nội dung")
        @Size(max = 5000, message = "Nội dung tối đa 5000 ký tự")
        String body,

        @Size(max = 300, message = "Đường dẫn tối đa 300 ký tự")
        @Pattern(regexp = "^/(?![/\\\\]).*$", message = "Đường dẫn phải là đường dẫn nội bộ, bắt đầu bằng một dấu /")
        String link,

        Boolean important
) {
    public UpdateNotificationRequest {
        title = title == null ? null : title.trim();
        body = body == null ? null : body.trim();
        link = link == null || link.isBlank() ? null : link.trim();
        // Jackson 3 không tự điền false cho boolean nguyên thủy bị thiếu (400) → dùng Boolean, mặc định false ở đây
        important = Boolean.TRUE.equals(important);
    }
}
