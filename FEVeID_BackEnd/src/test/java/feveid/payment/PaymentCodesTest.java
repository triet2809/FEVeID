package feveid.payment;

import feveid.payment.config.PaymentSettings;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// Hàm thuần, không cần Spring/Docker
class PaymentCodesTest {

    @Test
    void generate_hasPrefixAndNoConfusingCharacters() {
        for (int i = 0; i < 1000; i++) {
            assertThat(PaymentCodes.generate()).matches("^FEV[ABCDEFGHJKMNPQRSTUVWXYZ23456789]{8}$");
        }
    }

    @Test
    void generate_isRandom() {
        Set<String> codes = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            codes.add(PaymentCodes.generate());
        }
        assertThat(codes).hasSize(1000);
    }

    @Test
    void findIn_codeInsideBankContent() {
        // Ngân hàng hay chèn thêm mã giao dịch / chữ trước sau
        assertThat(PaymentCodes.findIn("MBVCB.1234567.FEV7K2QXM9A.CT tu 0123 NGUYEN VAN AN"))
                .contains("FEV7K2QXM9A");
        assertThat(PaymentCodes.findIn("FEV7K2QXM9A")).contains("FEV7K2QXM9A");
    }

    @Test
    void findIn_lowercase_isFound() {
        assertThat(PaymentCodes.findIn("chuyen tien fev7k2qxm9a")).contains("FEV7K2QXM9A");
    }

    @Test
    void findIn_noCode_isEmpty() {
        assertThat(PaymentCodes.findIn("chuyen tien ve dem nhac")).isEmpty();
        assertThat(PaymentCodes.findIn(null)).isEmpty();
        // Thiếu ký tự, hoặc chứa ký tự đã loại (0, O, 1, I, L)
        assertThat(PaymentCodes.findIn("FEV7K2QXM9")).isEmpty();
        assertThat(PaymentCodes.findIn("FEV0K2QXM9A")).isEmpty();
    }

    @Test
    void settings_configuredOnlyWithBankAndAccount() {
        assertThat(new PaymentSettings("MBBank", "0123456789", "A", 15, "").isConfigured()).isTrue();
        assertThat(new PaymentSettings("", "0123456789", "A", 15, "").isConfigured()).isFalse();
        assertThat(new PaymentSettings("MBBank", "  ", "A", 15, "").isConfigured()).isFalse();
        assertThat(new PaymentSettings("MBBank", "1", "A", 15, "").getHold()).isEqualTo(Duration.ofMinutes(15));
    }
}
