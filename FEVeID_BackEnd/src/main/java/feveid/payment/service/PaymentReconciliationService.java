package feveid.payment.service;

import feveid.payment.dto.PaymentTransactionPageResponse;
import feveid.payment.dto.PaymentTransactionResponse;
import feveid.payment.dto.ResolvePaymentRequest;
import feveid.payment.enums.PaymentTransactionFilter;

// Trang đối soát giao dịch tiền vào cho HR/BCN (Bài 18.4, requirements.md 12.2)
public interface PaymentReconciliationService {

    // Mới nhận trước. page bắt đầu từ 0, size kẹp trong 1..100
    PaymentTransactionPageResponse getTransactions(PaymentTransactionFilter filter, int page, int size);

    PaymentTransactionResponse resolve(String staffEmail, Long transactionId, ResolvePaymentRequest request);
}
