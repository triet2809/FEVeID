package feveid.shop.dto;

import feveid.shop.entity.Reward;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

// Một gian hàng đang mở nhìn từ phía member (requirements.md 11.3): số dư của kỳ đó + các món không bị ẩn.
// Buổi tổng kết gộp nhiều kỳ thì GET /api/shop trả nhiều gian hàng, mỗi gian dùng điểm của kỳ đó
public record ShopResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long termId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String termName,
        // Số dư điểm của tôi trong kỳ này (không phải kỳ hiện tại)
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long balance,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<Item> rewards
) {
    // Đặt tên rõ trong OpenAPI: mặc định springdoc lấy tên record lồng là "Item", dễ trùng với DTO khác về sau
    @Schema(name = "ShopRewardItem")
    public record Item(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
            String description,
            String imageUrl,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int pointCost,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long remaining,
            // null = không giới hạn
            Integer limitPerMember,
            // Số lượt tôi đang giữ (RESERVED + DELIVERED), để hiện "đã đổi 1/2"
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long myCount
    ) {
        public static Item from(Reward reward, long redeemedCount, long myCount) {
            return new Item(
                    reward.getId(),
                    reward.getName(),
                    reward.getDescription(),
                    reward.getImageUrl(),
                    reward.getPointCost(),
                    reward.getQuantity() - redeemedCount,
                    reward.getLimitPerMember(),
                    myCount
            );
        }
    }
}
