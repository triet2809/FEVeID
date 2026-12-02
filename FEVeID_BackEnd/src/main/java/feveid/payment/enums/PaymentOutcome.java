package feveid.payment.enums;

// Kết quả xử lý một giao dịch tiền vào (Bài 18.2). Khớp CHECK trong V20.
// Chỉ MATCHED và OVERPAID làm đăng ký chuyển sang CONFIRMED; các kết quả còn lại để HR đối soát (Bài 18.4)
public enum PaymentOutcome {
    // Đủ đúng số tiền, đăng ký -> CONFIRMED
    MATCHED,
    // Chuyển thừa: vẫn CONFIRMED, HR hoàn phần thừa ngoài hệ thống (chốt 02/12)
    OVERPAID,
    // Chuyển thiếu: đăng ký vẫn PENDING_PAYMENT
    UNDERPAID,
    // Mã đúng nhưng đăng ký không còn chờ thanh toán: đã hết hạn / đã hủy / đã trả bằng giao dịch khác
    NOT_PENDING,
    // Nội dung chuyển khoản không có mã FEV...
    NO_CODE,
    // Có mã đúng định dạng nhưng không trỏ tới đăng ký nào (gõ nhầm)
    UNKNOWN_CODE;

    public boolean confirmsRegistration() {
        return this == MATCHED || this == OVERPAID;
    }

    // Có vào danh sách đối soát của HR không (Bài 18.4). OVERPAID đã xác nhận vé nhưng còn phần thừa phải hoàn
    public boolean needsReview() {
        return this != MATCHED;
    }
}
