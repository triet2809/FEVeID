package feveid.registration.job;

import feveid.registration.service.PaymentHoldExpiryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

// Bài 18.3: định kỳ nhả các chỗ giữ đã quá hạn thanh toán. Lớp này chỉ lo "khi nào chạy";
// "làm gì" nằm ở PaymentHoldExpiryService (có transaction, test gọi thẳng được mà không phải chờ hẹn giờ)
@Component
@RequiredArgsConstructor
public class PaymentHoldExpiryJob {
    private final PaymentHoldExpiryService paymentHoldExpiryService;

    // TODO (chủ dự án viết, Bài 18.3): gắn @Scheduled để hàm này tự chạy lặp lại.
    //  - Khoảng cách đọc từ cấu hình app.payment.expiry-check-interval (dạng Duration, vd PT1M = 1 phút),
    //    không ghi cứng số trong code -> dùng thuộc tính dạng ...String = "${...}"
    //  - Chọn fixedDelay hay fixedRate? (fixedDelay: đếm từ lúc lần trước CHẠY XONG; fixedRate: đếm từ lúc
    //    lần trước BẮT ĐẦU). Câu hỏi kiểm tra số 1 hỏi vì sao chọn cái đó
    // Không cần try/catch: job ném lỗi thì Spring ghi log ERROR rồi vẫn hẹn lần chạy sau
    public void run() {
        paymentHoldExpiryService.expireOverdue();
    }
}
