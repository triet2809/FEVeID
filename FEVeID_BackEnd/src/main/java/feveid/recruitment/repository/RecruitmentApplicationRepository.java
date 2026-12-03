package feveid.recruitment.repository;

import feveid.recruitment.entity.RecruitmentApplication;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RecruitmentApplicationRepository extends JpaRepository<RecruitmentApplication, Long> {

    boolean existsByRoundIdAndEmailIgnoreCase(Long roundId, String email);

    boolean existsByRoundId(Long roundId);

    long countByRoundId(Long roundId);

    // Mọi đơn của một đợt, mới nộp trước. Một đợt chỉ vài trăm đơn nên lọc theo ban/trạng thái ở service
    @EntityGraph(attributePaths = "department")
    List<RecruitmentApplication> findByRoundIdOrderByCreatedAtDescIdDesc(Long roundId);

    @EntityGraph(attributePaths = {"department", "round"})
    Optional<RecruitmentApplication> findWithDetailsById(Long id);

    // HR đổi trạng thái: khóa dòng rồi mới kiểm tra bước chuyển, 2 người bấm cùng lúc thì người sau thấy bản mới
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM RecruitmentApplication a WHERE a.id = :id")
    Optional<RecruitmentApplication> findByIdForUpdate(@Param("id") Long id);

    // Số đơn của từng đợt cho trang danh sách đợt
    @Query("SELECT a.round.id AS roundId, COUNT(a) AS total FROM RecruitmentApplication a GROUP BY a.round.id")
    List<RoundCountRow> countByRound();

    interface RoundCountRow {
        Long getRoundId();

        long getTotal();
    }
}
