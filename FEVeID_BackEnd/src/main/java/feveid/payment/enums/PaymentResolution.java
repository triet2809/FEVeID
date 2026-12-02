package feveid.payment.enums;

// HR đã xử lý một giao dịch cần đối soát thế nào (Bài 18.4). Khớp CHECK trong V21
public enum PaymentResolution {
    // Dùng tiền của giao dịch này xác nhận một đăng ký đang PENDING_PAYMENT (HR nhập mã thanh toán của đăng ký đó)
    CONFIRMED_REGISTRATION,
    // Đã chuyển trả tiền ngoài hệ thống (toàn bộ, hoặc phần thừa của OVERPAID)
    REFUNDED,
    // Đã xem, không cần làm gì thêm (vd tiền ủng hộ CLB, không liên quan vé)
    NO_ACTION
}
