package feveid.event.events;

import feveid.point.enums.PointTransactionType;

import java.util.List;

// Phát khi chốt sự kiện xong (cuối EventFinalizationServiceImpl.finalizeEvent). Chỉ chứa dữ liệu thuần, không chứa
// entity: listener chạy sau, lazy-load một entity từ đây có thể hỏng; id + số là đủ.
// awards lấy từ chính các dòng sổ cái vừa ghi (vai trò + điểm thật), khách không có tài khoản không có dòng nào
public record EventFinalizedEvent(Long eventId, String eventName, List<PointAward> awards) {

    public record PointAward(Long memberId, PointTransactionType type, int points) {
    }
}
