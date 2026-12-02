package feveid.payment.events;

// Một đăng ký vừa được xác nhận nhờ tiền chuyển khoản (Bài 18.4): webhook tự khớp (MATCHED / OVERPAID) hoặc HR
// xác nhận tay trên trang đối soát. Người nghe: email xác nhận (PaymentConfirmationEmailListener).
// paidAmount = số tiền của giao dịch, có thể lớn hơn giá vé (chuyển thừa) -> email nhắc sẽ được hoàn phần thừa
public record RegistrationPaidEvent(Long registrationId, long paidAmount) {
}
