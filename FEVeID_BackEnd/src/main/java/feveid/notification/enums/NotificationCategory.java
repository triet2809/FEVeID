package feveid.notification.enums;

// Loại nội dung (để frontend chọn icon/lọc). Sau này thêm TICKET, RECRUITMENT: thêm giá trị ở đây
// và sửa CHECK ở một migration mới
public enum NotificationCategory {
    GENERAL,
    EVENT,
    POINTS,
    SHOP,
    MEMBER
}
