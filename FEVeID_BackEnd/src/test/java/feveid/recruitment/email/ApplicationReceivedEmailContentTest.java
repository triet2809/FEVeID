package feveid.recruitment.email;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ApplicationReceivedEmailContentTest {

    @Test
    void content() {
        ApplicationReceivedEmailContent content =
                ApplicationReceivedEmailContent.of("Le Ung Vien", "Tuyển CTV Fall 2026", "Ban Truyền thông");

        assertThat(content.subject()).isEqualTo("[FEVeID] Đã nhận đơn ứng tuyển CTV");
        assertThat(content.text())
                .startsWith("Chào Le Ung Vien,")
                .contains("- Đợt tuyển: Tuyển CTV Fall 2026")
                .contains("- Ban mong muốn: Ban Truyền thông")
                .endsWith("vui lòng không trả lời email này.");
    }
}
