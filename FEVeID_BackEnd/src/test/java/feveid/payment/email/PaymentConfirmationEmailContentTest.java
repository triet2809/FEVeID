package feveid.payment.email;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

// Hàm thuần: không Spring, không Docker
class PaymentConfirmationEmailContentTest {

    @Test
    void fullContent() {
        PaymentConfirmationEmailContent content = PaymentConfirmationEmailContent.of("Nguyen Van An", "Đêm nhạc",
                Instant.parse("2026-12-05T01:00:00Z"), "Hội trường A", 50_000, 50_000, "FEVABCDEFGH",
                "https://fpteventclub.id.vn/app/my-events");

        assertThat(content.subject()).isEqualTo("[FEVeID] Đăng ký thành công: Đêm nhạc");
        assertThat(content.text())
                .startsWith("Chào Nguyen Van An,")
                .contains("- Giá vé: 50.000 đ")
                .contains("- Mã thanh toán: FEVABCDEFGH")
                // 01:00 UTC = 08:00 giờ VN
                .contains("- Thời gian: 08:00 ngày 05/12/2026")
                .contains("- Địa điểm: Hội trường A")
                .contains("Xem chi tiết: https://fpteventclub.id.vn/app/my-events")
                .doesNotContain("thừa");
    }

    @Test
    void noScheduleNoLocation_skipsThoseLines() {
        String text = PaymentConfirmationEmailContent.of("Khach", "Hội thảo", null, "  ", 1_500_000, 1_500_000,
                "FEVABCDEFGH", "https://x/events/5").text();

        assertThat(text).contains("- Giá vé: 1.500.000 đ")
                .doesNotContain("Thời gian:")
                .doesNotContain("Địa điểm:");
    }

    @Test
    void overpaid_mentionsRefund() {
        String text = PaymentConfirmationEmailContent.of("An", "Đêm nhạc", null, null, 50_000, 60_000,
                "FEVABCDEFGH", "https://x").text();

        assertThat(text).contains("Bạn đã chuyển 60.000 đ, thừa 10.000 đ");
    }
}
