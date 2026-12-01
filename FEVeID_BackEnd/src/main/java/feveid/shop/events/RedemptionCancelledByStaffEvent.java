package feveid.shop.events;

// Phát khi HR/BCN hủy giúp một lượt đổi quà (chủ lượt tự hủy thì KHÔNG phát: họ đã biết).
// pointsRefunded = số điểm đã hoàn vào kỳ của món quà
public record RedemptionCancelledByStaffEvent(Long redemptionId, Long memberId, String rewardName, int pointsRefunded) {
}
