package feveid.proposal.events;

import feveid.proposal.enums.ProposalDecision;

// BCN vừa ra quyết định: báo cho người đề xuất. eventId chỉ có khi APPROVED
public record ProposalDecidedEvent(Long proposalId, String title, Long proposerId, Long reviewerId,
                                   ProposalDecision decision, String feedback, Long eventId) {
}
