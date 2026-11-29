package feveid.account.dto;

import feveid.account.enums.AccountRole;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateAccountRequest(
        @NotBlank
        @Email
        @Size(max = 255)
        String email,

        // BCrypt chỉ dùng 72 byte đầu và Spring Security mới ném lỗi (→ 500) nếu dài hơn → chặn từ đây
        @NotBlank
        @Size(min = 6, max = 72)
        String password,

        @NotBlank
        @Size(max = 100)
        String fullName,

        @Size(max = 20)
        String studentCode,

        // Không gửi = MEMBER. Chỉ HR gọi được API này (@PreAuthorize ở AccountController),
        // nên chỉ HR tạo được tài khoản HR/PRESIDENT
        @Schema(description = "Role toàn CLB; bỏ trống = MEMBER")
        AccountRole role
) {
    public CreateAccountRequest {
        if (studentCode != null) {
            studentCode = studentCode.trim();
            if (studentCode.isEmpty()) {
                studentCode = null;
            }
        }
        if (role == null) {
            role = AccountRole.MEMBER;
        }
    }
}
