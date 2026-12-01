package feveid.notification.email;

// Phát ngay khi một thông báo có important = true vừa được tạo (BCN/Trưởng ban tick "Quan trọng", hoặc hệ thống gửi
// vd sự kiện bị hủy, bị loại khỏi CLB). Chỉ mang id: người nghe ở AFTER_COMMIT tự đọc lại dữ liệu ĐÃ commit
public record ImportantNotificationCreatedEvent(Long notificationId) {
}
