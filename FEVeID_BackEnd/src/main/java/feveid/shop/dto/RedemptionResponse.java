package feveid.shop.dto;

import feveid.shop.entity.Redemption;
import feveid.shop.enums.RedemptionStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

// Một lượt đổi quà (requirements.md 11.3: "quà đã đăng ký và trạng thái nhận quà")
public record RedemptionResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long rewardId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String rewardName,
        String rewardImageUrl,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long termId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String termName,
        // Số điểm đã trừ lúc đổi (không phải giá hiện tại của món quà)
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int pointsSpent,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) RedemptionStatus status,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,
        Instant deliveredAt,
        Instant cancelledAt,
        // null = tự hủy (hoặc chưa hủy); có giá trị = HR/BCN hủy giúp
        String cancelledByName
) {
    public static RedemptionResponse from(Redemption r) {
        return new RedemptionResponse(
                r.getId(),
                r.getReward().getId(),
                r.getReward().getName(),
                r.getReward().getImageUrl(),
                r.getReward().getTerm().getId(),
                r.getReward().getTerm().getName(),
                r.getPointsSpent(),
                r.getStatus(),
                r.getCreatedAt(),
                r.getDeliveredAt(),
                r.getCancelledAt(),
                r.getCancelledBy() == null ? null : r.getCancelledBy().getFullName()
        );
    }
}
