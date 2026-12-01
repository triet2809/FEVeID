package feveid.notification.email;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

// Người nghe email (Bài 17.4). Nghe ImportantNotificationCreatedEvent do NotificationServiceImpl phát khi tạo
// thông báo quan trọng, rồi giao việc gửi cho NotificationMailer (chạy nền).
//
// Dòng thời gian của một request:
//   publishEvent → [@EventListener] ghi thông báo (17.3) → ... → COMMIT → [AFTER_COMMIT] ← hàm dưới đây chạy ở đây
// Email đã gửi thì không rút lại được → chỉ gửi khi dữ liệu ĐÃ lưu thật. Rollback thì hàm này không bao giờ chạy
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationEmailListener {
    private final MailSettings settings;
    private final NotificationMailer mailer;

    // LÕI 17.4 (1/2) – CHỦ DỰ ÁN TỰ VIẾT, khoảng 10 dòng. Chạy NotificationEmailListenerTest (3 test, không cần Docker)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onImportantNotification(ImportantNotificationCreatedEvent event) {
        if (!settings.isEnabled()){
            log.info("Email đang tắt (app.enabled=false), bỏ qua thông báo{}",event.notificationId());
            return;
        }
        try {
            mailer.sendToRecipients(event.notificationId());  // ⭐ trả về NGAY: hàm bên kia là @Async
        } catch  (Exception e) {
            // ⭐ dữ liệu đã commit; để lỗi lọt ra thì người dùng nhận 500 dù thao tác đã lưu xong
            log.error("Không xếp được việc gửi email cho thông báo {}", event.notificationId(), e);
        }
    }
}
