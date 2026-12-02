package feveid.proposal.enums;

import java.util.EnumSet;
import java.util.Set;

// Các tab trên trang duyệt đề xuất của BCN. Không có tab nào chứa DRAFT: bản nháp là việc riêng của người đề xuất
public enum ProposalFilter {
    PENDING(EnumSet.of(ProposalStatus.SUBMITTED, ProposalStatus.UNDER_REVIEW)),
    REVISION_REQUIRED(EnumSet.of(ProposalStatus.REVISION_REQUIRED)),
    DECIDED(EnumSet.of(ProposalStatus.APPROVED, ProposalStatus.REJECTED)),
    ALL(EnumSet.complementOf(EnumSet.of(ProposalStatus.DRAFT)));

    private final Set<ProposalStatus> statuses;

    ProposalFilter(Set<ProposalStatus> statuses) {
        this.statuses = statuses;
    }

    public Set<ProposalStatus> statuses() {
        return statuses;
    }
}
