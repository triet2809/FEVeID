package feveid.payment.entity;

import feveid.payment.enums.PaymentOutcome;
import feveid.registration.entity.Registration;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

// Một giao dịch tiền vào SePay báo qua webhook (V20). Ghi bằng PaymentTransactionRepository.insertIfAbsent
// (câu INSERT ... ON CONFLICT DO NOTHING), entity này chỉ dùng để đọc (test, trang đối soát Bài 18.4)
@Getter
@Setter
@Entity
@Table(name = "payment_transactions")
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentTransaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "provider_tx_id", nullable = false, updatable = false)
    private Long providerTxId;

    @Column(name = "amount", nullable = false, updatable = false)
    private Long amount;

    @Column(name = "content", columnDefinition = "TEXT", updatable = false)
    private String content;

    @Column(name = "gateway", length = 50, updatable = false)
    private String gateway;

    @Column(name = "account_number", length = 30, updatable = false)
    private String accountNumber;

    @Column(name = "reference_code", length = 100, updatable = false)
    private String referenceCode;

    @Column(name = "transferred_at", updatable = false)
    private Instant transferredAt;

    @Column(name = "received_at", nullable = false, updatable = false)
    private Instant receivedAt;

    @Column(name = "payment_code", length = 20, updatable = false)
    private String paymentCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "registration_id", updatable = false)
    private Registration registration;

    @Enumerated(EnumType.STRING)
    @Column(name = "outcome", nullable = false, length = 20)
    private PaymentOutcome outcome;
}
