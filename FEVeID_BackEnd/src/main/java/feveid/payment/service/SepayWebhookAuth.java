package feveid.payment.service;

import feveid.payment.config.PaymentSettings;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

// Chống GỬI GIẢ webhook (Bài 18.2). URL webhook mở công khai (permitAll) vì SePay không có tài khoản trong
// hệ thống, nên ai biết URL cũng POST được "đã nhận 50.000đ, mã FEV...". Chỉ SePay biết khóa bí mật
// -> request phải có header đúng: "Authorization: Apikey <app.payment.webhook-key>"
@Component
@RequiredArgsConstructor
public class SepayWebhookAuth {
    static final String SCHEME = "Apikey ";

    private final PaymentSettings paymentSettings;

    public boolean isValid(String authorizationHeader) {
        String key = paymentSettings.getWebhookKey();
        // Chưa dặt khóa: nếu không chặn thì header "Apikey" (khóa rỗng) sẽ khớp
        if(key.isEmpty() || authorizationHeader == null) {
            return false;
        }
        // So hết mọi byte dù sai ngay byte đầu -> thời gian phản hồi không lộ khóa đúng được bao nhiêu ký tự
        return MessageDigest.isEqual(authorizationHeader.getBytes(StandardCharsets.UTF_8),
                (SCHEME + key).getBytes(StandardCharsets.UTF_8));

    }
}
