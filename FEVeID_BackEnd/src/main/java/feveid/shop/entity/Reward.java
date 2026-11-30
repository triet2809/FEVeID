package feveid.shop.entity;

import feveid.term.entity.Term;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

// Một phần quà trong gian hàng của một kỳ. Không có cột "còn lại": tính từ redemptions lúc đọc (V15)
@Getter
@Setter
@Entity
@Table(name = "rewards")
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Reward {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Gian hàng của kỳ nào; không đổi sau khi tạo
    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "term_id", nullable = false, updatable = false)
    private Term term;

    @Size(max = 200)
    @NotNull
    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Size(max = 2000)
    @Column(name = "description", length = 2000)
    private String description;

    @Size(max = 500)
    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "point_cost", nullable = false)
    private int pointCost;

    // Tổng số lượng
    @Column(name = "quantity", nullable = false)
    private int quantity;

    // null = không giới hạn
    @Column(name = "limit_per_member")
    private Integer limitPerMember;

    @Builder.Default
    @Column(name = "hidden", nullable = false)
    private boolean hidden = false;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
