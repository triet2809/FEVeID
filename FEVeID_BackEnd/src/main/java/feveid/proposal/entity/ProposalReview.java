package feveid.proposal.entity;

import feveid.member.entity.Member;
import feveid.proposal.enums.ProposalDecision;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.Instant;

// Một lần BCN ra quyết định cho đề xuất (V22). Chỉ thêm, không sửa: là lịch sử góp ý qua các vòng chỉnh sửa
@Getter
@Setter
@Entity
@Table(name = "proposal_reviews")
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProposalReview {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proposal_id", nullable = false, updatable = false)
    private EventProposal proposal;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reviewer_member_id", nullable = false, updatable = false)
    private Member reviewer;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "decision", nullable = false, length = 20, updatable = false)
    private ProposalDecision decision;

    @Size(max = 2000)
    @Column(name = "feedback", length = 2000, updatable = false)
    private String feedback;

    // Lấy từ Clock (không dùng @CreationTimestamp) để test đặt giờ được
    @NotNull
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
