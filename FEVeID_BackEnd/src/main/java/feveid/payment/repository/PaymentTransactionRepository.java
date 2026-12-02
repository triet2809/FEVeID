package feveid.payment.repository;

import feveid.payment.entity.PaymentTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {

    boolean existsByProviderTxId(Long providerTxId);

    List<PaymentTransaction> findAllByOrderByIdAsc();

    // Ghi giao dịch nếu provider_tx_id CHƯA có. Trả về số dòng đã ghi: 1 = ghi mới, 0 = đã có (gửi trùng).
    // Vì sao không dùng save(): 2 lần gửi cùng id tới CÙNG LÚC đều qua được existsByProviderTxId (chưa ai commit),
    // save() của lần sau sẽ vấp unique constraint -> exception -> 500. ON CONFLICT DO NOTHING thì Postgres để
    // câu INSERT sau ĐỢI câu trước commit, thấy trùng thì bỏ qua êm, không lỗi.
    // Đặt outcome dạng chuỗi vì câu SQL thuần không biết enum Java
    @Modifying
    @Query(value = """
            INSERT INTO payment_transactions (provider_tx_id, amount, content, gateway, account_number,
                reference_code, transferred_at, received_at, payment_code, registration_id, outcome)
            VALUES (:providerTxId, :amount, :content, :gateway, :accountNumber,
                :referenceCode, :transferredAt, :receivedAt, :paymentCode, :registrationId, :outcome)
            ON CONFLICT (provider_tx_id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("providerTxId") Long providerTxId,
                       @Param("amount") Long amount,
                       @Param("content") String content,
                       @Param("gateway") String gateway,
                       @Param("accountNumber") String accountNumber,
                       @Param("referenceCode") String referenceCode,
                       @Param("transferredAt") Instant transferredAt,
                       @Param("receivedAt") Instant receivedAt,
                       @Param("paymentCode") String paymentCode,
                       @Param("registrationId") Long registrationId,
                       @Param("outcome") String outcome);
}
