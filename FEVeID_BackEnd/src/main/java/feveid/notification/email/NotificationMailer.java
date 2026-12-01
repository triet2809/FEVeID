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
       // 1. Đọc thông báo; bị trước khi tới lượt gửi thì thôi
        Optional<Notification> found = notificationRepository.findById(notificationId);
        if(found.isEmpty()){
            log.info("Thông báo {} không còn (đã bị xóa), không gửi email", notificationId);
            return;
        }
        Notification n = found.get();
        // 2. Nội dung thư: tiêu đề có "[FEV]", link nội bộ thành link đầy đủ
        NotificationEmailContent content = NotificationEmailContent.of(n.getTitle(),n.getBody(), n.getLink(), settings.getBaseUrl());

        // 3. Danh sách người nhận
        List<String> emails = recipientRepository.findRecipientEmails(notificationId);

        // 4. Gửi lần lượt, mỗi người một try/catch
        int sent = 0;
        for(String email : emails){
            try{
                emailSender.send(email, content.subject(), content.text());
                sent++;
            } catch (Exception e){
                // ⭐ một hộp thư hỏng không được chặn cả CLB
                log.warn("Gửi email thông báo {} tới {} thất bại: {}", notificationId, email, e.getMessage());
            }
        }
        // 5. Tổng kết
        log.info("Email thông báo {}: đã gửi {}/{}", notificationId, sent, emails.size());
    }
}
