package feveid.proposal.repository;

import feveid.proposal.entity.ProposalReview;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProposalReviewRepository extends JpaRepository<ProposalReview, Long> {
    // Cũ trước: đọc như một cuộc hội thoại
    @EntityGraph(attributePaths = "reviewer")
    List<ProposalReview> findByProposalIdOrderByCreatedAtAscIdAsc(Long proposalId);
}
