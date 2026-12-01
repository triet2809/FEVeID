package feveid.notification.email;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// Nội dung email (hàm thuần, không cần Spring/Docker)
class NotificationEmailContentTest {

    @Test
    void subjectHasPrefix_linkBecomesAbsolute() {
        NotificationEmailContent content = NotificationEmailContent.of(
                "Sự kiện bị hủy", "Đêm nhạc đã bị hủy.", "/app/my-events", "https://fpteventclub.id.vn");

        assertThat(content.subject()).isEqualTo("[FEVeID] Sự kiện bị hủy");
        assertThat(content.text())
                .startsWith("Đêm nhạc đã bị hủy.")
                .contains("Xem chi tiết: https://fpteventclub.id.vn/app/my-events")
                .contains("không trả lời");
    }

    @Test
    void noLink_noDetailLine() {
        NotificationEmailContent content = NotificationEmailContent.of("Tiêu đề", "Nội dung", null, "https://x.vn");

        assertThat(content.text()).doesNotContain("Xem chi tiết");
    }
}
