package feveid.payment.email;

import feveid.common.config.TimeConfig;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

// Email "đăng ký thành công" sau khi nhận được tiền (requirements.md 12.2, Bài 18.4).
// Hàm thuần (không Spring, không DB) -> test bằng JUnit thường
public record PaymentConfirmationEmailContent(String subject, String text) {

    static final String SUBJECT_PREFIX = "[FEVeID] Đăng ký thành công: ";
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm 'ngày' dd/MM/yyyy")
            .withZone(TimeConfig.CLUB_ZONE);

    // startsAt: giờ bắt đầu sự kiện (giai đoạn ONGOING đầu tiên), null = chưa có lịch.
    // location: null/rỗng = không ghi. ticketUrl: link đầy đủ để xem vé/sự kiện
    public static PaymentConfirmationEmailContent of(String recipientName, String eventName, Instant startsAt,
                                                     String location, long ticketPrice, long paidAmount,
                                                     String paymentCode, String ticketUrl) {
        StringBuilder text = new StringBuilder()
                .append("Chào ").append(recipientName).append(",\n\n")
                .append("CLB đã nhận được thanh toán, bạn đã đăng ký thành công sự kiện \"")
                .append(eventName).append("\".\n\n")
                .append("- Giá vé: ").append(formatVnd(ticketPrice)).append('\n')
                .append("- Mã thanh toán: ").append(paymentCode).append('\n');
        if (startsAt != null) {
            text.append("- Thời gian: ").append(TIME.format(startsAt)).append('\n');
        }
        if (location != null && !location.isBlank()) {
            text.append("- Địa điểm: ").append(location).append('\n');
        }
        if (paidAmount > ticketPrice) {
            text.append("\nBạn đã chuyển ").append(formatVnd(paidAmount)).append(", thừa ")
                    .append(formatVnd(paidAmount - ticketPrice))
                    .append(". CLB sẽ liên hệ để hoàn lại phần thừa.\n");
        }
        text.append("\nXem chi tiết: ").append(ticketUrl)
                .append("\n\nVui lòng giữ email này để đối chiếu khi cần.")
                .append("\n\n—\nEmail tự động từ hệ thống FEVeID, vui lòng không trả lời email này.");
        return new PaymentConfirmationEmailContent(SUBJECT_PREFIX + eventName, text.toString());
    }

    // 1500000 -> "1.500.000 đ" (dấu chấm ngăn cách hàng nghìn như cách viết tiền ở Việt Nam)
    static String formatVnd(long amount) {
        return String.format(Locale.ROOT, "%,d", amount).replace(',', '.') + " đ";
    }
}
