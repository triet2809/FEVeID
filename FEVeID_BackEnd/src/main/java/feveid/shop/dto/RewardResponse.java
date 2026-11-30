package feveid.shop.dto;

import feveid.shop.entity.Reward;
import io.swagger.v3.oas.annotations.media.Schema;

// Phần quà nhìn từ phía HR/BCN (có cả món ẩn và số đã đổi)
public record RewardResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long termId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String termName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
        String description,
        String imageUrl,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int pointCost,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int quantity,
        // null = không giới hạn
        Integer limitPerMember,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean hidden,
        // Số lượt RESERVED + DELIVERED
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long redeemedCount,
        // quantity - redeemedCount
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long remaining
) {
    public static RewardResponse from(Reward reward, long redeemedCount) {
        return new RewardResponse(
                reward.getId(),
                reward.getTerm().getId(),
                reward.getTerm().getName(),
                reward.getName(),
                reward.getDescription(),
                reward.getImageUrl(),
                reward.getPointCost(),
                reward.getQuantity(),
                reward.getLimitPerMember(),
                reward.isHidden(),
                redeemedCount,
                reward.getQuantity() - redeemedCount
        );
    }
}
