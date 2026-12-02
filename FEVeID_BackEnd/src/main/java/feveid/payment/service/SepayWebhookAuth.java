package feveid.payment.service;

import feveid.payment.config.PaymentSettings;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

// Chống GỬI GIẢ webhook (Bài 18.2). URL webhook mở công khai (permitAll) vì SePay không có tài khoản trong
// hệ thống, nên ai biết URL cũng POST được "đã nhận 50.000đ, mã FEV...". Chỉ SePay biết khóa bí mật
// -> request phải có header đúng: "Authorization: Apikey <app.payment.webhook-key>"
@Component
@RequiredArgsConstructor
public class SepayWebhookAuth {
    static final String SCHEME = "Apikey ";

    private final PaymentSettings paymentSettings;

    // TODO (chủ dự án viết, Bài 18.2):
    //  1. Chưa cấu hình khóa (paymentSettings.getWebhookKey() rỗng) -> false. Không thì header "Apikey " sẽ
    //     khớp khóa rỗng và ai cũng gửi giả được
    //  2. header null -> false
    //  3. So header với SCHEME + khóa bằng MessageDigest.isEqual(a.getBytes(UTF_8), b.getBytes(UTF_8)),
    //     KHÔNG dùng String.equals: equals dừng ngay ở ký tự sai đầu tiên -> đo thời gian phản hồi là dò được
    //     khóa từng ký tự một (timing attack). isEqual luôn so hết, mất thời gian như nhau
    public boolean isValid(String authorizationHeader) {
        throw new UnsupportedOperationException("TODO Bài 18.2");
    }
}
