package feveid.payment.enums;

// Bộ lọc trên trang đối soát (Bài 18.4)
public enum PaymentTransactionFilter {
    // Chưa xử lý và không phải MATCHED (mặc định)
    NEEDS_REVIEW,
    // HR đã xử lý
    RESOLVED,
    // Mọi giao dịch, kể cả MATCHED
    ALL
}
