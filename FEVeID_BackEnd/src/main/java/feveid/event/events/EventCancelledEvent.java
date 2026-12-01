package feveid.event.events;

import java.util.List;

// Phát khi hủy sự kiện. registeredMemberIds = thành viên có đăng ký còn hiệu lực lúc hủy (khách không có tài khoản
// nên không có trong danh sách)
public record EventCancelledEvent(Long eventId, String eventName, List<Long> registeredMemberIds) {
}
