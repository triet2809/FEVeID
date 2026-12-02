package feveid.payment.repository;

import feveid.payment.entity.PaymentTransaction;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {

    boolean existsByProviderTxId(Long providerTxId);

    List<PaymentTransaction> findAllByOrderByIdAsc();

    // ---------- Đối soát (Bài 18.4) ----------

    // Mỗi dòng trên trang đối soát hiện cả đăng ký (sự kiện, người trả, email) và người xử lý: lấy kèm trong cùng
    // câu SELECT, tránh N+1. Toàn quan hệ ManyToOne nên phân trang vẫn làm trong DB (không như JOIN một collection).
    // Danh sách attributePaths phải chép lại ở cả 3 hàm vì annotation không nhận mảng khai báo sẵn

    // Chưa xử lý và không phải MATCHED (khớp điều kiện của index một phần idx_payment_transactions_needs_review)
    @EntityGraph(attributePaths = {
            "registration", "registration.event", "registration.member", "registration.member.account",
            "resolvedRegistration", "resolvedRegistration.event",
            "resolvedRegistration.member", "resolvedRegistration.member.account",
            "resolvedBy"})
    @Query(value = """
            SELECT t FROM PaymentTransaction t
            WHERE t.resolution IS NULL AND t.outcome <> feveid.payment.enums.PaymentOutcome.MATCHED
            """, countQuery = """
            SELECT count(t) FROM PaymentTransaction t
            WHERE t.resolution IS NULL AND t.outcome <> feveid.payment.enums.PaymentOutcome.MATCHED
            """)
    Page<PaymentTransaction> findNeedsReview(Pageable pageable);

    @EntityGraph(attributePaths = {
            "registration", "registration.event", "registration.member", "registration.member.account",
            "resolvedRegistration", "resolvedRegistration.event",
            "resolvedRegistration.member", "resolvedRegistration.member.account",
            "resolvedBy"})
    @Query(value = "SELECT t FROM PaymentTransaction t WHERE t.resolution IS NOT NULL",
            countQuery = "SELECT count(t) FROM PaymentTransaction t WHERE t.resolution IS NOT NULL")
    Page<PaymentTransaction> findResolved(Pageable pageable);

    @EntityGraph(attributePaths = {
            "registration", "registration.event", "registration.member", "registration.member.account",
            "resolvedRegistration", "resolvedRegistration.event",
            "resolvedRegistration.member", "resolvedRegistration.member.account",
            "resolvedBy"})
    @Query(value = "SELECT t FROM PaymentTransaction t", countQuery = "SELECT count(t) FROM PaymentTransaction t")
    Page<PaymentTransaction> findAllWithDetails(Pageable pageable);

    // Khóa dòng giao dịch khi HR xử lý: 2 người bấm "Xử lý" cùng lúc thì người sau đợi, đọc lại thấy đã xử lý -> 409
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM PaymentTransaction t WHERE t.id = :id")
    Optional<PaymentTransaction> findByIdForUpdate(@Param("id") Long id);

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
