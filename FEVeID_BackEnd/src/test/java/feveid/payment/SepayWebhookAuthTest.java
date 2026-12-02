package feveid.payment;

import feveid.payment.config.PaymentSettings;
import feveid.payment.service.SepayWebhookAuth;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// Bài 18.2: kiểm tra khóa webhook là hàm thuần -> JUnit thường, không Spring/Docker
class SepayWebhookAuthTest {

    private static SepayWebhookAuth withKey(String key) {
        return new SepayWebhookAuth(new PaymentSettings("MBBank", "0123456789", "TEST", 15, key));
    }

    @Test
    void correctKey_isValid() {
        assertThat(withKey("s3cret").isValid("Apikey s3cret")).isTrue();
    }

    @Test
    void wrongOrMissingHeader_isInvalid() {
        SepayWebhookAuth auth = withKey("s3cret");
        assertThat(auth.isValid(null)).isFalse();
        assertThat(auth.isValid("")).isFalse();
        assertThat(auth.isValid("Apikey wrong")).isFalse();
        // Đúng khóa nhưng sai kiểu xác thực
        assertThat(auth.isValid("Bearer s3cret")).isFalse();
        assertThat(auth.isValid("s3cret")).isFalse();
        // Chỉ đúng phần đầu / thừa phần cuối
        assertThat(auth.isValid("Apikey s3cre")).isFalse();
        assertThat(auth.isValid("Apikey s3cret2")).isFalse();
    }

    @Test
    void noKeyConfigured_rejectsEverything() {
        // Quên đặt PAYMENT_WEBHOOK_KEY: không được để "Apikey " (khóa rỗng) lọt qua
        SepayWebhookAuth auth = withKey("");
        assertThat(auth.isValid("Apikey ")).isFalse();
        assertThat(auth.isValid("Apikey")).isFalse();
        assertThat(auth.isValid(null)).isFalse();
    }
}
