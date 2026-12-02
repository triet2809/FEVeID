package feveid.proposal.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import feveid.proposal.enums.ProposalDecision;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// BCN ra quyết định cho một đề xuất đang UNDER_REVIEW
public record ProposalDecisionRequest(
        @NotNull(message = "Chọn quyết định")
        ProposalDecision decision,

        // Bắt buộc khi từ chối hoặc yêu cầu sửa; khi duyệt thì tùy chọn
        @Size(max = 2000, message = "Nhận xét tối đa 2000 ký tự")
        String feedback
) {
    public ProposalDecisionRequest {
        if (feedback != null) {
            feedback = feedback.trim();
            if (feedback.isEmpty()) {
                feedback = null;
            }
        }
    }

    @JsonIgnore
    @AssertTrue(message = "Nhập nhận xét khi từ chối hoặc yêu cầu chỉnh sửa")
    public boolean isFeedbackPresentWhenNeeded() {
        return decision == null || decision == ProposalDecision.APPROVED || feedback != null;
    }
}
