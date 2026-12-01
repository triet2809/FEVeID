package feveid.notification.service;

import feveid.notification.dto.CreateNotificationRequest;
import feveid.notification.dto.NotificationPageResponse;
import feveid.notification.dto.SentNotificationResponse;
import feveid.notification.dto.UnreadCountResponse;
import feveid.notification.dto.UpdateNotificationRequest;
import feveid.notification.enums.NotificationCategory;

import java.util.Collection;
import java.util.List;

// Tham số email = authentication.getName() của người gọi (không nhận id người gọi từ client)
public interface NotificationService {

    // ---------- Mọi thành viên: hộp thư của mình ----------

    // Mới nhất trước. unreadOnly = chỉ thông báo chưa đọc. size bị giới hạn 1..100
    NotificationPageResponse getMyNotifications(String email, boolean unreadOnly, int page, int size);

    UnreadCountResponse getMyUnreadCount(String email);

    // read = true: đã đọc, false: chưa đọc. Thông báo không gửi cho mình → 404 (không lộ là có tồn tại)
    void markRead(String email, Long notificationId, boolean read);

    // Một câu UPDATE
    void markAllRead(String email);

    // ---------- Người đăng: BCN (CLUB hoặc DEPARTMENT), Trưởng/Phó ban (DEPARTMENT, chỉ ban của mình) ----------

    SentNotificationResponse create(String email, CreateNotificationRequest request);

    // Chỉ sửa nội dung, không đổi người nhận
    SentNotificationResponse update(String email, Long notificationId, UpdateNotificationRequest request);

    void delete(String email, Long notificationId);

    // Thông báo do mình đăng (BCN: mọi thông báo của người đăng), kèm số người nhận / đã đọc
    List<SentNotificationResponse> getSent(String email);

    // ---------- Nội bộ cho các module khác (Bài 17.3), không có endpoint ----------

    // Tạo một thông báo PERSONAL do hệ thống gửi tới các thành viên này. Danh sách rỗng (hoặc không có ai tồn tại)
    // thì không tạo gì. Chạy trong transaction của người gọi: người gọi rollback thì thông báo cũng không có
    void notifyMembers(Collection<Long> memberIds, NotificationCategory category, String title, String body,
                       String link, boolean important);

    // Tạo một thông báo CLUB do hệ thống gửi tới mọi thành viên chưa bị loại (vd công bố sự kiện mới). Dùng lại đúng
    // câu INSERT ... SELECT của thông báo toàn CLB do BCN đăng, nên "mọi thành viên chưa bị loại" chỉ định nghĩa ở một chỗ
    void notifyClub(NotificationCategory category, String title, String body, String link, boolean important);
}
