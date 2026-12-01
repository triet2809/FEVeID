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
        // TODO 1: email đang tắt (settings.isEnabled() == false) → log.info(...) rồi return.
        //         Máy chưa cấu hình bưu điện vẫn chạy bình thường, chỉ không gửi thư

        // TODO 2: giao việc: mailer.sendToRecipients(event.notificationId()).
        //         Hàm đó gắn @Async nên trả về NGAY, thư được gửi trên luồng "mail-" phía sau

        // TODO 3: bọc TODO 2 trong try/catch RuntimeException → log.error(...).
        //         Gợi ý vì sao: hàng đợi gửi mail đầy thì Spring ném TaskRejectedException ngay lúc gọi. Lúc này dữ liệu
        //         ĐÃ commit; để lỗi bay ra thì người dùng nhận 500 dù thao tác của họ đã lưu xong
    }
}
