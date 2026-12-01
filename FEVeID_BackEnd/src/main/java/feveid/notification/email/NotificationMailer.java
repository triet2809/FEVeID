package feveid.notification.email;

import feveid.common.config.AsyncConfig;
import feveid.notification.entity.Notification;
import feveid.notification.repository.NotificationRecipientRepository;
import feveid.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

// Gửi email của một thông báo tới mọi người nhận, chạy NỀN trên luồng "mail-" (AsyncConfig).
// Ai gọi sendToRecipients(...) cũng được trả về ngay; việc gửi (có thể vài phút với cả CLB) diễn ra phía sau.
//
// Lưu ý @Async chỉ có tác dụng khi được gọi từ BEAN KHÁC (ở đây: NotificationEmailListener gọi sang).
// Gọi từ chính class này (this.sendToRecipients) thì đi thẳng, không qua proxy của Spring → chạy đồng bộ
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationMailer {
    private final NotificationRepository notificationRepository;
    private final NotificationRecipientRepository recipientRepository;
    private final EmailSender emailSender;
    private final MailSettings settings;

    // LÕI 17.4 (2/2) – CHỦ DỰ ÁN TỰ VIẾT, khoảng 25 dòng. Chạy NotificationEmailTest (7 test, cần Docker)
    @Async(AsyncConfig.MAIL_EXECUTOR)
    public void sendToRecipients(Long notificationId) {
        // TODO 1: đọc thông báo: notificationRepository.findById(notificationId).
        //         Không thấy (BCN xóa ngay sau khi đăng, trước khi tới lượt gửi) → log.info(...) rồi return.
        //         Không cần @Transactional: mỗi hàm repository tự mở transaction đọc riêng; ta chỉ đọc title/body/link

        // TODO 2: dựng nội dung: NotificationEmailContent.of(title, body, link, settings.getBaseUrl())
        //         → có sẵn content.subject() và content.text()

        // TODO 3: lấy danh sách email: recipientRepository.findRecipientEmails(notificationId) (đã xếp theo email)

        // TODO 4: gửi lần lượt: emailSender.send(email, subject, text).
        //         MỖI NGƯỜI một try/catch RuntimeException: một hộp thư hỏng thì log.warn(...) rồi gửi tiếp người sau,
        //         đừng để một người làm cả CLB không nhận được. Đếm số thư gửi thành công

        // TODO 5: log.info tổng kết, vd "Email thông báo 12: đã gửi 48/50"
    }
}
