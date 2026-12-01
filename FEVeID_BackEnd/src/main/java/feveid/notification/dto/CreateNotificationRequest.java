package feveid.notification.dto;

import feveid.notification.enums.NotificationScope;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

// Đăng thông báo (requirements.md 3.2, 5.5). Chỉ nhận CLUB hoặc DEPARTMENT; PERSONAL do hệ thống gửi nên bị từ chối ở service
public record CreateNotificationRequest(
        @NotNull(message = "Chọn phạm vi gửi")
        NotificationScope scope,

        // Chỉ dùng khi scope = DEPARTMENT; scope = CLUB thì phải để trống
        List<@NotNull(message = "Mã ban không được để trống") Long> departmentIds,

        @NotBlank(message = "Nhập tiêu đề")
        @Size(max = 200, message = "Tiêu đề tối đa 200 ký tự")
        String title,

        @NotBlank(message = "Nhập nội dung")
        @Size(max = 5000, message = "Nội dung tối đa 5000 ký tự")
        String body,

        // Đường dẫn nội bộ của web, vd /app/events/5. Chặn "//..." và "http..." để khỏi thành liên kết ra ngoài
        @Size(max = 300, message = "Đường dẫn tối đa 300 ký tự")
        @Pattern(regexp = "^/(?![/\\\\]).*$", message = "Đường dẫn phải là đường dẫn nội bộ, bắt đầu bằng một dấu /")
        String link,

        // Thông báo quan trọng sẽ được gửi thêm email (Bài 17.4). Không gửi = false
        Boolean important
) {
    public CreateNotificationRequest {
        title = title == null ? null : title.trim();
        body = body == null ? null : body.trim();
        // Ô đường dẫn để trống ở form gửi lên chuỗi rỗng → coi như không có
        link = link == null || link.isBlank() ? null : link.trim();
        // Jackson 3 không tự điền false cho boolean nguyên thủy bị thiếu (400) → dùng Boolean, mặc định false ở đây
        important = Boolean.TRUE.equals(important);
        // Bỏ trùng, giữ thứ tự; không gửi = danh sách rỗng (service khỏi kiểm tra null)
        departmentIds = departmentIds == null ? List.of() : departmentIds.stream().distinct().toList();
    }
}
