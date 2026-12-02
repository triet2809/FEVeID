package feveid.payment.service;

import feveid.payment.dto.SepayWebhookRequest;

public interface PaymentWebhookService {
    // Xử lý một giao dịch SePay báo về (đã qua kiểm tra khóa). Không ném lỗi nghiệp vụ: mọi giao dịch tiền vào
    // đều được ghi lại kèm kết quả (PaymentOutcome); gửi lại cùng id thì không làm gì
    void handle(SepayWebhookRequest request);
}
