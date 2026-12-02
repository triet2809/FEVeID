package feveid.recruitment.entity;

import feveid.department.entity.Department;
import feveid.recruitment.enums.ApplicationStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

// Đơn ứng tuyển CTV của khách (V24). Không gắn tài khoản: ứng viên chưa phải thành viên
@Getter
@Setter
@Entity
@Table(name = "recruitment_applications")
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecruitmentApplication {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "round_id", nullable = false, updatable = false)
    private RecruitmentRound round;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false, updatable = false)
    private Department department;

    @NotNull
    @Size(max = 100)
    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @NotNull
    @Size(max = 255)
    @Column(name = "email", nullable = false)
    private String email;

    @NotNull
    @Size(max = 20)
    @Column(name = "phone", nullable = false, length = 20)
    private String phone;

    @Size(max = 20)
    @Column(name = "student_code", length = 20)
    private String studentCode;

    @NotNull
    @Size(max = 200)
    @Column(name = "school", nullable = false, length = 200)
    private String school;

    @NotNull
    @Size(max = 100)
    @Column(name = "major", nullable = false, length = 100)
    private String major;

    @NotNull
    @Size(max = 20)
    @Column(name = "cohort", nullable = false, length = 20)
    private String cohort;

    @NotNull
    @Size(max = 3000)
    @Column(name = "introduction", nullable = false, length = 3000)
    private String introduction;

    @Size(max = 500)
    @Column(name = "cv_url", length = 500)
    private String cvUrl;

    @NotNull
    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ApplicationStatus status = ApplicationStatus.APPLIED;

    @Size(max = 2000)
    @Column(name = "note", length = 2000)
    private String note;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
