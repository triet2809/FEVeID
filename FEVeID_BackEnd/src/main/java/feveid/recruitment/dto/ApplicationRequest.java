package feveid.recruitment.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Khách nộp đơn ứng tuyển CTV (requirements.md 1). Không cần tài khoản
public record ApplicationRequest(
        // Đợt khách thấy lúc mở trang: HR đổi đợt giữa chừng thì đơn không lọt sang đợt khác
        @NotNull
        Long roundId,

        @NotNull(message = "Chọn ban mong muốn")
        Long departmentId,

        @NotBlank(message = "Nhập họ tên")
        @Size(max = 100, message = "Họ tên tối đa 100 ký tự")
        String fullName,

        @NotBlank(message = "Nhập email")
        @Email(message = "Email không hợp lệ")
        @Size(max = 255)
        String email,

        // Số Việt Nam: 0xxxxxxxxx hoặc +84xxxxxxxxx, giống GuestRegistrationRequest
        @NotBlank(message = "Nhập số điện thoại")
        @Pattern(regexp = "^(0|\\+84)\\d{9,10}$", message = "Số điện thoại không hợp lệ")
        String phone,

        @Size(max = 20, message = "MSSV tối đa 20 ký tự")
        String studentCode,

        @NotBlank(message = "Nhập trường")
        @Size(max = 200, message = "Tên trường tối đa 200 ký tự")
        String school,

        @NotBlank(message = "Nhập ngành học")
        @Size(max = 100, message = "Ngành tối đa 100 ký tự")
        String major,

        @NotBlank(message = "Nhập khóa")
        @Size(max = 20, message = "Khóa tối đa 20 ký tự")
        String cohort,

        @NotBlank(message = "Giới thiệu bản thân và lý do muốn tham gia")
        @Size(max = 3000, message = "Phần giới thiệu tối đa 3000 ký tự")
        String introduction,

        @Size(max = 500, message = "Link tối đa 500 ký tự")
        @Pattern(regexp = "^https?://\\S+$", message = "Link CV phải bắt đầu bằng http:// hoặc https://")
        String cvUrl,

        // Ô bẫy (honeypot): form ẩn ô này nên người thật luôn để trống; bot tự điền mọi ô thì điền cả ô này
        String website
) {
    public ApplicationRequest {
        fullName = trimToNull(fullName);
        email = trimToNull(email);
        phone = phone == null ? null : phone.replace(" ", "");  // "0912 345 678" -> "0912345678"
        studentCode = trimToNull(studentCode);
        school = trimToNull(school);
        major = trimToNull(major);
        cohort = trimToNull(cohort);
        introduction = trimToNull(introduction);
        cvUrl = trimToNull(cvUrl);
    }

    @JsonIgnore
    public boolean isLikelyBot() {
        return website != null && !website.isBlank();
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
