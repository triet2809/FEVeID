package feveid.notification.email;

// Gửi MỘT email văn bản thường tới MỘT người. Tách thành interface để test thay bằng mock (không cần bưu điện thật).
// Lỗi bưu điện (sai mật khẩu, mạng, địa chỉ hỏng) → ném RuntimeException (MailException của Spring)
public interface EmailSender {
    void send(String to, String subject, String text);
}
