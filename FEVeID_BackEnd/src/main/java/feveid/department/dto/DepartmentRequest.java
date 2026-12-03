package feveid.department.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DepartmentRequest(
        @NotBlank(message = "Nhập tên ban")
        @Size(max = 100, message = "Tên ban tối đa 100 ký tự")
        String name,

        @Size(max = 1000, message = "Mô tả tối đa 1000 ký tự")
        String description
) {
    public DepartmentRequest {
        if (name != null) {
            name = name.trim();
        }
        // Ô mô tả để trống ở form gửi lên "" -> lưu null
        description = description == null || description.isBlank() ? null : description.trim();
    }
}
