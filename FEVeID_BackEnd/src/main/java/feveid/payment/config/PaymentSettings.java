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

    public PaymentSettings(@Value("${app.payment.bank:}") String bank,
                           @Value("${app.payment.account-number:}") String accountNumber,
                           @Value("${app.payment.account-name:}") String accountName,
                           @Value("${app.payment.hold-minutes:15}") long holdMinutes) {
        this.bank = bank.trim();
        this.accountNumber = accountNumber.trim();
        this.accountName = accountName.trim();
        this.hold = Duration.ofMinutes(holdMinutes);
    }

    // Chưa điền tài khoản thì không nhận đăng ký sự kiện có phí (QR sẽ trỏ vào tài khoản rỗng)
    public boolean isConfigured() {
        return !bank.isEmpty() && !accountNumber.isEmpty();
    }
}
