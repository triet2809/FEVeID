package feveid.account.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
        @NotNull(message = "Hãy nhập mật khẩu hiện tại")
        String currentPassword,

        // BCrypt chỉ dùng 72 byte đầu và Spring Security mới ném lỗi nếu dài hơn → chặn từ đây
        @NotBlank(message = "Hãy nhập mật khẩu mới")
        @Size(min = 8, max = 72, message = "Mật khẩu mới dài từ 8 đến 72 ký tự")
        String newPassword
) {
}