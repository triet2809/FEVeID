package feveid.notification.email;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// Cấu hình email (app.mail.* trong application.properties). Thông tin bưu điện (host, mật khẩu) là spring.mail.*,
// Spring tự đọc để tạo JavaMailSender
@Getter
@Component
public class MailSettings {
    // false: không gửi thật, chỉ ghi log
    private final boolean enabled;
    private final String from;
    private final String baseUrl;

    public MailSettings(@Value("${app.mail.enabled:false}") boolean enabled,
                        @Value("${app.mail.from:FEVeID <no-reply@feveid.local>}") String from,
                        @Value("${app.mail.base-url:http://localhost:5173}") String baseUrl) {
        this.enabled = enabled;
        this.from = from;
        // Bỏ "/" cuối để ghép với link "/app/..." không thành "//app/..."
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }
}
