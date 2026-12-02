package feveid.recruitment.email;

import feveid.notification.email.MailSettings;
import feveid.recruitment.events.ApplicationSubmittedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

// Cùng khuôn với PaymentConfirmationEmailListener: chỉ gửi khi đơn ĐÃ lưu thật (sau commit),
// và lỗi xếp hàng không lọt ra ngoài (lọt ra = khách thấy lỗi dù đơn đã nộp xong)
@Slf4j
@Component
@RequiredArgsConstructor
public class ApplicationReceivedEmailListener {
    private final MailSettings settings;
    private final ApplicationReceivedMailer mailer;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onApplicationSubmitted(ApplicationSubmittedEvent event) {
        if (!settings.isEnabled()) {
            log.info("Email đang tắt (app.mail.enabled=false), bỏ qua email xác nhận đơn {}", event.applicationId());
            return;
        }
        try {
            mailer.send(event.applicationId());
        } catch (Exception e) {
            log.error("Không xếp được việc gửi email xác nhận đơn {}", event.applicationId(), e);
        }
    }
}
