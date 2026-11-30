package feveid.shop.entity;

import feveid.member.entity.Member;
import feveid.shop.enums.RedemptionStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

// Một lượt đổi quà = đúng 1 món. Điểm bị trừ/hoàn nằm ở sổ cái (point_transactions.redemption_id)
@Getter
@Setter
@Entity
@Table(name = "redemptions")
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Redemption {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reward_id", nullable = false, updatable = false)
    private Reward reward;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false, updatable = false)
    private Member member;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private RedemptionStatus status;

    // Số điểm đã trừ, chụp lúc đổi (V16): hủy thì hoàn đúng số này dù HR đã đổi giá quà
    @Column(name = "points_spent", nullable = false, updatable = false)
    private int pointsSpent;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    // Có giá trị <=> DELIVERED (CHECK trong V15)
    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "delivered_by_member_id")
    private Member deliveredBy;

    // Có giá trị <=> CANCELLED (CHECK trong V15)
    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    // null = member tự hủy; có giá trị = HR/BCN hủy giúp
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cancelled_by_member_id")
    private Member cancelledBy;
}
