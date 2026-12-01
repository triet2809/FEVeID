package feveid.point.events;

// Phát khi HR/BCN cộng/trừ điểm tay thành công. amount có dấu (âm = trừ)
public record PointsAdjustedEvent(Long memberId, int amount, String reason, String termName, Long actorMemberId) {
}
