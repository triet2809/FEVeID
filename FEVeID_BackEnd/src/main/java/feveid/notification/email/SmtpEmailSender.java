package feveid.notification.email;

import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

// Gửi qua bưu điện SMTP cấu hình ở spring.mail.* (Mailpit trên máy dev, Gmail khi deploy).
// JavaMailSender do Spring Boot tự tạo từ spring-boot-starter-mail
@Component
@RequiredArgsConstructor
public class SmtpEmailSender implements EmailSender {
    private final JavaMailSender mailSender;
    private final MailSettings settings;

    @Override
    public void send(String to, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(settings.getFrom());
        message.setTo(to);   // mỗi thư MỘT người nhận: không lộ email của các thành viên khác cho nhau
        message.setSubject(subject);
        message.setText(text);
        mailSender.send(message);
    }
}
