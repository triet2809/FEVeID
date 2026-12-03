package feveid.recruitment.entity;

import feveid.department.entity.Department;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

// Một đợt tuyển CTV (V24)
@Getter
@Setter
@Entity
@Table(name = "recruitment_rounds")
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecruitmentRound {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Size(max = 200)
    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Size(max = 5000)
    @Column(name = "description", length = 5000)
    private String description;

    @NotNull
    @Column(name = "opens_at", nullable = false)
    private Instant opensAt;

    @NotNull
    @Column(name = "closes_at", nullable = false)
    private Instant closesAt;

    @Builder.Default
    @Column(name = "is_open", nullable = false)
    private boolean open = false;

    // Bảng nối thuần (chỉ 2 khóa) nên dùng @ManyToMany, không cần entity riêng
    @Builder.Default
    @ManyToMany
    @JoinTable(name = "recruitment_round_departments",
            joinColumns = @JoinColumn(name = "round_id"),
            inverseJoinColumns = @JoinColumn(name = "department_id"))
    private Set<Department> departments = new LinkedHashSet<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // Đang nhận đơn: HR đã mở và đang trong khung giờ
    public boolean isAccepting(Instant now) {
        return open && !now.isBefore(opensAt) && now.isBefore(closesAt);
    }

    public boolean recruits(Long departmentId) {
        return departments.stream().anyMatch(d -> d.getId().equals(departmentId));
    }
}
