package feveid.proposal.dto;

import feveid.proposal.entity.EventProposal;
import feveid.proposal.enums.ProposalStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

// Một dòng trong danh sách đề xuất (của tôi / của BCN)
public record ProposalSummaryResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String title,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ProposalStatus status,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long proposerId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String proposerName,
        String departmentName,
        Instant expectedStartAt,
        // null = chưa gửi lần nào (DRAFT)
        Instant submittedAt,
        // BCN đã nhận duyệt
        String reviewerName,
        // Sự kiện tạo ra khi duyệt; null nếu chưa duyệt hoặc sự kiện đã bị xóa
        Long eventId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt
) {
    public static ProposalSummaryResponse from(EventProposal p) {
        return new ProposalSummaryResponse(
                p.getId(), p.getTitle(), p.getStatus(), p.getProposer().getId(), p.getProposer().getFullName(),
                p.getDepartment() == null ? null : p.getDepartment().getName(),
                p.getExpectedStartAt(), p.getSubmittedAt(),
                p.getReviewer() == null ? null : p.getReviewer().getFullName(),
                p.getEvent() == null ? null : p.getEvent().getId(),
                p.getUpdatedAt());
    }
}
