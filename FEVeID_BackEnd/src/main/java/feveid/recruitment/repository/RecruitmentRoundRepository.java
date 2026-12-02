package feveid.recruitment.repository;

import feveid.recruitment.entity.RecruitmentRound;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RecruitmentRoundRepository extends JpaRepository<RecruitmentRound, Long> {

    // Lấy kèm các ban đang tuyển trong cùng câu SELECT, tránh N+1
    @EntityGraph(attributePaths = "departments")
    List<RecruitmentRound> findAllByOrderByOpensAtDescIdDesc();

    @EntityGraph(attributePaths = "departments")
    Optional<RecruitmentRound> findWithDepartmentsById(Long id);

    // Tối đa một đợt mở (unique index V24)
    @EntityGraph(attributePaths = "departments")
    Optional<RecruitmentRound> findFirstByOpenTrue();

    // SELECT ... FOR UPDATE: các đơn nộp vào cùng một đợt xếp hàng lần lượt, nên "kiểm tra email trùng rồi lưu"
    // không bị 2 request cùng lọt qua bước kiểm tra. Không kèm EntityGraph: Postgres không cho FOR UPDATE trên
    // LEFT JOIN của collection; các ban được nạp lười sau đó, vẫn trong cùng transaction
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM RecruitmentRound r WHERE r.id = :id")
    Optional<RecruitmentRound> findByIdForUpdate(@Param("id") Long id);
}
