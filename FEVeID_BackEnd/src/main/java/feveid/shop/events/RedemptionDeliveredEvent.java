package feveid.shop.events;

// Phát khi HR/BCN đánh dấu đã trao quà. memberId = chủ lượt đổi; actorMemberId = người trao
public record RedemptionDeliveredEvent(Long redemptionId, Long memberId, String rewardName, Long actorMemberId) {
}
