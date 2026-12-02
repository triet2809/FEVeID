package feveid.proposal.enums;

// Quyết định của BCN cho một đề xuất đang UNDER_REVIEW. Trùng tên với trạng thái đích để đổi qua lại dễ
public enum ProposalDecision {
    APPROVED,
    REJECTED,
    REVISION_REQUIRED;

    public ProposalStatus toStatus() {
        return ProposalStatus.valueOf(name());
    }
}
