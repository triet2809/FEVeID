package feveid.proposal.dto;

import feveid.proposal.entity.EventProposal;
import feveid.proposal.entity.ProposalReview;
import feveid.proposal.enums.ProposalDecision;
import feveid.proposal.enums.ProposalStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

// Chi tiết một đề xuất, kèm lịch sử góp ý của BCN
public record ProposalResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String title,
        String objective,
        String planDescription,
        Instant expectedStartAt,
        Instant expectedEndAt,
        String expectedLocation,
        Integer expectedParticipants,
        Long estimatedBudget,
        Long departmentId,
        String departmentName,
        String planDocumentUrl,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ProposalStatus status,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long proposerId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String proposerName,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String proposerEmail,
        Instant submittedAt,
        String reviewerName,
        Long eventId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt,
        // true = người đang xem là người đề xuất và đề xuất đang ở DRAFT / REVISION_REQUIRED
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean editable,
        // Cũ trước
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<Review> reviews
) {
    public static ProposalResponse from(EventProposal p, List<ProposalReview> reviews, boolean viewerIsProposer) {
        return new ProposalResponse(
                p.getId(), p.getTitle(), p.getObjective(), p.getPlanDescription(),
                p.getExpectedStartAt(), p.getExpectedEndAt(), p.getExpectedLocation(),
                p.getExpectedParticipants(), p.getEstimatedBudget(),
                p.getDepartment() == null ? null : p.getDepartment().getId(),
                p.getDepartment() == null ? null : p.getDepartment().getName(),
                p.getPlanDocumentUrl(), p.getStatus(),
                p.getProposer().getId(), p.getProposer().getFullName(), p.getProposer().getAccount().getEmail(),
                p.getSubmittedAt(),
                p.getReviewer() == null ? null : p.getReviewer().getFullName(),
                p.getEvent() == null ? null : p.getEvent().getId(),
                p.getCreatedAt(), p.getUpdatedAt(),
                viewerIsProposer && p.getStatus().isEditableByProposer(),
                reviews.stream().map(Review::from).toList());
    }

    @Schema(name = "ProposalReviewResponse")
    public record Review(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ProposalDecision decision,
            String feedback,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String reviewerName,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt
    ) {
        static Review from(ProposalReview r) {
            return new Review(r.getId(), r.getDecision(), r.getFeedback(), r.getReviewer().getFullName(),
                    r.getCreatedAt());
        }
    }
}
