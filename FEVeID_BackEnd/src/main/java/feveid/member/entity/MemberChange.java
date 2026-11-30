package feveid.member.entity;

import feveid.member.enums.MemberChangeType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Immutable;

import java.time.Instant;

// Một lần đổi vai trò / trạng thái (Personal Journey). Giống PointTransaction: @Immutable + không @Setter,
// Hibernate không bao giờ sinh UPDATE; DB cũng chặn bằng trigger (V17)
@Getter
@Entity
@Immutable
@Table(name = "member_changes")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class MemberChange {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private MemberChangeType type;

    // Tên enum (vd "CTV", "HR"). null = giá trị ban đầu lúc tạo tài khoản
    @Column(name = "from_value", length = 30)
    private String fromValue;

    @Column(name = "to_value", nullable = false, length = 30)
    private String toValue;

    // HR thực hiện; null = hệ thống
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "changed_by_member_id")
    private Member changedBy;

    @CreationTimestamp
    @Column(name = "changed_at", nullable = false, updatable = false)
    private Instant changedAt;
}
