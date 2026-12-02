package feveid.registration.service;

// Bài 18.3: hết hạn giữ chỗ chờ thanh toán -> EXPIRED, trả chỗ cho người khác (requirements 12.2)
public interface PaymentHoldExpiryService {

    // Chuyển mọi đăng ký PENDING_PAYMENT đã quá payment_expires_at sang EXPIRED. Trả về số đăng ký đã chuyển.
    // Gọi bao nhiêu lần cũng được: lần sau không còn gì để chuyển thì trả 0
    int expireOverdue();
}
