package feveid.proposal.entity;

import feveid.department.entity.Department;
import feveid.event.entity.Event;
import feveid.member.entity.Member;
import feveid.proposal.enums.ProposalStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

// Một đề xuất tổ chức sự kiện (V22). Lịch sử quyết định của BCN nằm ở ProposalReview
@Getter
@Setter
@Entity
@Table(name = "event_proposals")
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EventProposal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proposer_member_id", nullable = false, updatable = false)
    private Member proposer;

    @NotNull
    @Size(max = 200)
    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Size(max = 2000)
    @Column(name = "objective", length = 2000)
    private String objective;

    @Column(name = "plan_description", columnDefinition = "TEXT")
    private String planDescription;

    @Column(name = "expected_start_at")
    private Instant expectedStartAt;

    @Column(name = "expected_end_at")
    private Instant expectedEndAt;

    @Size(max = 300)
    @Column(name = "expected_location", length = 300)
    private String expectedLocation;

    @Column(name = "expected_participants")
    private Integer expectedParticipants;

    @Column(name = "estimated_budget")
    private Long estimatedBudget;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;

    @Size(max = 500)
    @Column(name = "plan_document_url", length = 500)
    private String planDocumentUrl;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private ProposalStatus status = ProposalStatus.DRAFT;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewer_member_id")
    private Member reviewer;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id", unique = true)
    private Event event;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
