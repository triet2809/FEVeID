package feveid.payment.email;

import feveid.notification.email.MailSettings;
import feveid.payment.events.RegistrationPaidEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

// Nghe RegistrationPaidEvent (webhook tự khớp hoặc HR xác nhận tay) rồi giao việc gửi cho mailer chạy nền.
// Cùng khuôn với NotificationEmailListener (Bài 17.4): chỉ gửi khi đăng ký ĐÃ thật sự CONFIRMED trong DB (sau commit),
// và không để lỗi xếp hàng lọt ra ngoài (với webhook: lọt ra = trả lỗi cho SePay dù tiền đã ghi nhận xong)
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentConfirmationEmailListener {
    private final MailSettings settings;
    private final PaymentConfirmationMailer mailer;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onRegistrationPaid(RegistrationPaidEvent event) {
        if (!settings.isEnabled()) {
            log.info("Email đang tắt (app.mail.enabled=false), bỏ qua email xác nhận đăng ký {}",
                    event.registrationId());
            return;
        }
        try {
            mailer.send(event.registrationId(), event.paidAmount());
        } catch (Exception e) {
            log.error("Không xếp được việc gửi email xác nhận cho đăng ký {}", event.registrationId(), e);
        }
    }
}
