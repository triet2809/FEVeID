package feveid.payment.config;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;

// Tài khoản nhận tiền vé (app.payment.* trong application.properties, giá trị thật trong .env).
// Số tài khoản không phải bí mật (in trên QR cho ai cũng thấy) nhưng là thông tin cá nhân -> không commit
@Getter
@Component
public class PaymentSettings {
    // Tên ngắn của ngân hàng theo SePay, vd "MBBank", "Vietcombank", "TPBank" (danh sách: qr.sepay.vn/banks.json)
    private final String bank;
    private final String accountNumber;
    // Tên chủ tài khoản, chỉ để hiện cho người chuyển kiểm tra trước khi bấm chuyển
    private final String accountName;
    // Thời gian giữ chỗ chờ thanh toán (chốt 01/12: 15 phút)
    private final Duration hold;
    // Khóa bí mật SePay gửi kèm webhook trong header "Authorization: Apikey <khóa>" (Bài 18.2). Đây LÀ bí mật:
    // ai có khóa thì giả được "đã nhận tiền". Rỗng = không nhận webhook nào (mọi request 401)
    private final String webhookKey;

    public PaymentSettings(@Value("${app.payment.bank:}") String bank,
                           @Value("${app.payment.account-number:}") String accountNumber,
                           @Value("${app.payment.account-name:}") String accountName,
                           @Value("${app.payment.hold-minutes:15}") long holdMinutes,
                           @Value("${app.payment.webhook-key:}") String webhookKey) {
        this.bank = bank.trim();
        this.accountNumber = accountNumber.trim();
        this.accountName = accountName.trim();
        this.hold = Duration.ofMinutes(holdMinutes);
        this.webhookKey = webhookKey.trim();
    }

    // Chưa điền tài khoản thì không nhận đăng ký sự kiện có phí (QR sẽ trỏ vào tài khoản rỗng)
    public boolean isConfigured() {
        return !bank.isEmpty() && !accountNumber.isEmpty();
    }
}
