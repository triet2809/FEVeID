package feveid.notification.email;

// Tiêu đề + nội dung email cho một thông báo. Hàm thuần (không Spring, không DB) → test bằng JUnit thường
public record NotificationEmailContent(String subject, String text) {

    static final String SUBJECT_PREFIX = "[FEVeID] ";

    // link: đường dẫn nội bộ của thông báo (vd "/app/events/5"), null = không có.
    // baseUrl: địa chỉ web (vd "https://fpteventclub.id.vn") để link trong email bấm được
    public static NotificationEmailContent of(String title, String body, String link, String baseUrl) {
        StringBuilder text = new StringBuilder(body);
        if (link != null) {
            text.append("\n\nXem chi tiết: ").append(baseUrl).append(link);
        }
        text.append("\n\n—\nEmail tự động từ hệ thống FEVeID, vui lòng không trả lời email này.");
        return new NotificationEmailContent(SUBJECT_PREFIX + title, text.toString());
    }
}
