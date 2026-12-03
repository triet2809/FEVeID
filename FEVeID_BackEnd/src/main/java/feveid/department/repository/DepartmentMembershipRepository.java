package feveid.department.repository;

import feveid.department.entity.DepartmentMembership;
import feveid.department.enums.DepartmentPosition;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface DepartmentMembershipRepository extends JpaRepository<DepartmentMembership, Long> {
    // Ban hiện tại của một thành viên (dòng đang mở)
    Optional<DepartmentMembership> findByMemberIdAndEndDateIsNull(Long memberId);

    boolean existsByDepartmentIdAndPositionAndEndDateIsNull(Long departmentId, DepartmentPosition position);

    //Lấy luôn member + account trong 1 query (chống N+1)
    @EntityGraph(attributePaths = {"member", "member.account"})
    List<DepartmentMembership> findByDepartmentIdAndEndDateIsNull(Long departmentId);
    // Trang "Các ban": trưởng ban hiện tại của mọi ban, kèm tên trong cùng câu SELECT
    @EntityGraph(attributePaths = "member")
    List<DepartmentMembership> findByPositionAndEndDateIsNull(DepartmentPosition position);

    // Ban hiện tại của người đang đăng nhập (authentication.name = email)
    Optional<DepartmentMembership> findByMemberAccountEmailAndEndDateIsNull(String email);

    // Personal Journey: mọi lần ở ban (kể cả đã rời), cũ nhất trước, kèm tên ban trong 1 câu SELECT
    @EntityGraph(attributePaths = "department")
    List<DepartmentMembership> findByMemberIdOrderByStartDateAscIdAsc(Long memberId);

    // Dashboard HR/BCN: số người đang ở mỗi ban (dòng đang mở). Ban chưa có ai thì không có dòng.
    // Người bị loại đã được đóng dòng ban lúc loại (MemberServiceImpl.changeStatus) nên không bị đếm
    @Query("""
            SELECT dm.department.id AS departmentId, COUNT(dm) AS count FROM DepartmentMembership dm
            WHERE dm.endDate IS NULL
            GROUP BY dm.department.id
            """)
    List<DepartmentCountRow> countCurrentByDepartment();

    interface DepartmentCountRow {
        Long getDepartmentId();

        long getCount();
    }
}
