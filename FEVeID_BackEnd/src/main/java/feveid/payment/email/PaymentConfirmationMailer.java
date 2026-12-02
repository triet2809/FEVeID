package feveid.payment.email;

import feveid.common.config.AsyncConfig;
import feveid.event.entity.Event;
import feveid.event.enums.PhaseKind;
import feveid.member.entity.Member;
import feveid.notification.email.EmailSender;
import feveid.notification.email.MailSettings;
import feveid.registration.entity.Registration;
import feveid.registration.repository.RegistrationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.Optional;

// Gửi email xác nhận đăng ký đã thanh toán, chạy NỀN trên luồng "mail-" (dùng chung hàng đợi với email thông báo).
// Webhook trả lời SePay ngay, không đợi bưu điện (SePay chỉ chờ 30 giây)
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentConfirmationMailer {
    private final RegistrationRepository registrationRepository;
    private final EmailSender emailSender;
    private final MailSettings settings;

    @Async(AsyncConfig.MAIL_EXECUTOR)
    public void send(Long registrationId, long paidAmount) {
        Optional<Registration> found = registrationRepository.findWithDetailsById(registrationId);
        if (found.isEmpty()) {
            log.warn("Đăng ký {} không còn, không gửi email xác nhận", registrationId);
            return;
        }
        Registration registration = found.get();
        Event event = registration.getEvent();
        Member member = registration.getMember();
        // Member xem vé ở "Sự kiện của tôi"; khách không có tài khoản -> trang công khai của sự kiện
        String to = member != null ? member.getAccount().getEmail() : registration.getGuestEmail();
        String name = member != null ? member.getFullName() : registration.getGuestName();
        String path = member != null ? "/app/my-events" : "/events/" + event.getId();

        PaymentConfirmationEmailContent content = PaymentConfirmationEmailContent.of(
                name, event.getName(), event.firstStartOf(PhaseKind.ONGOING), event.getLocation(),
                registration.getAmount(), paidAmount, registration.getPaymentCode(), settings.getBaseUrl() + path);
        try {
            emailSender.send(to, content.subject(), content.text());
            log.info("Đã gửi email xác nhận đăng ký {} tới {}", registrationId, to);
        } catch (Exception e) {
            // Vé vẫn hợp lệ (đã CONFIRMED), người đó vẫn thấy trong "Sự kiện của tôi"; chỉ ghi log
            log.warn("Gửi email xác nhận đăng ký {} tới {} thất bại: {}", registrationId, to, e.getMessage());
        }
    }
}
