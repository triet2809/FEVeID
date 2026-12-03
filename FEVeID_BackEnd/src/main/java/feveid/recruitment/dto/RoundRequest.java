package feveid.recruitment.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

// HR tạo / sửa đợt tuyển. Mở/đóng đợt là API riêng (PATCH /open)
public record RoundRequest(
        @NotBlank(message = "Nhập tên đợt tuyển")
        @Size(max = 200, message = "Tên tối đa 200 ký tự")
        String name,

        @Size(max = 5000, message = "Mô tả tối đa 5000 ký tự")
        String description,

        // ISO có múi giờ, vd "2026-12-10T00:00:00+07:00"
        @NotNull(message = "Chọn giờ mở đơn")
        Instant opensAt,

        @NotNull(message = "Chọn giờ đóng đơn")
        Instant closesAt,

        @NotEmpty(message = "Chọn ít nhất một ban đang tuyển")
        List<@NotNull Long> departmentIds
) {
    public RoundRequest {
        name = name == null ? null : name.trim();
        description = description == null || description.isBlank() ? null : description.trim();
    }

    @JsonIgnore
    @AssertTrue(message = "Giờ đóng đơn phải sau giờ mở đơn")
    public boolean isTimeOrdered() {
        return opensAt == null || closesAt == null || closesAt.isAfter(opensAt);
    }
}
