package feveid.registration.job;

import feveid.registration.service.PaymentHoldExpiryService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// Bài 18.3: định kỳ nhả các chỗ giữ đã quá hạn thanh toán. Lớp này chỉ lo "khi nào chạy";
// "làm gì" nằm ở PaymentHoldExpiryService (có transaction, test gọi thẳng được mà không phải chờ hẹn giờ)
@Component
@RequiredArgsConstructor
public class PaymentHoldExpiryJob {
    private final PaymentHoldExpiryService paymentHoldExpiryService;

    // Không cần try/catch: job ném lỗi thì Spring ghi log ERROR rồi vẫn hẹn lần chạy sau
    @Scheduled(fixedDelayString = "${app.payment.expiry-check-interval}")
    public void run() {
        paymentHoldExpiryService.expireOverdue();
    }
}
