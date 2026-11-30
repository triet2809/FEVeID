package feveid.shop.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

// Tạo/sửa phần quà (requirements.md 11.4). Kỳ nằm trên URL khi tạo, không đổi được khi sửa.
// Ảnh và ẩn/hiện có API riêng
public record RewardRequest(
        @Size(max = 200)
        @NotBlank
        String name,

        @Size(max = 2000)
        String description,

        @NotNull
        @Positive
        @Max(10_000)
        Integer pointCost,

        // 0 được: tạo trước, thêm số lượng sau. Không được nhỏ hơn số đã có người đổi (409)
        @NotNull
        @PositiveOrZero
        @Max(10_000)
        Integer quantity,

        // null = không giới hạn
        @Positive
        Integer limitPerMember
) {
    public RewardRequest {
        if (name != null) {
            name = name.trim();
        }
        if (description != null) {
            description = description.isBlank() ? null : description.trim();
        }
    }
}
