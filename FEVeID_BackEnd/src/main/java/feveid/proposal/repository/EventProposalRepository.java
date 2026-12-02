package feveid.proposal.repository;

import feveid.proposal.entity.EventProposal;
import feveid.proposal.enums.ProposalStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EventProposalRepository extends JpaRepository<EventProposal, Long> {

    // Danh sách hiện tên người đề xuất, ban, người nhận duyệt: lấy kèm trong cùng câu SELECT, tránh N+1
    @EntityGraph(attributePaths = {"proposer", "department", "reviewer"})
    List<EventProposal> findByProposerIdOrderByUpdatedAtDescIdDesc(Long proposerId);

    @EntityGraph(attributePaths = {"proposer", "department", "reviewer"})
    List<EventProposal> findByStatusInOrderBySubmittedAtDescIdDesc(Collection<ProposalStatus> statuses);

    @EntityGraph(attributePaths = {"proposer", "proposer.account", "department", "reviewer", "event"})
    Optional<EventProposal> findWithDetailsById(Long id);

    // SELECT ... FOR UPDATE: mọi thao tác ĐỔI TRẠNG THÁI đều khóa dòng đề xuất trước rồi mới kiểm tra trạng thái.
    // 2 BCN cùng bấm "Duyệt" thì người sau đợi, đọc lại thấy đã APPROVED -> 409, không tạo 2 sự kiện
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM EventProposal p WHERE p.id = :id")
    Optional<EventProposal> findByIdForUpdate(@Param("id") Long id);

    // Dashboard BCN (requirements 10): "Event Proposal chờ duyệt"
    long countByStatusIn(Collection<ProposalStatus> statuses);
}
