package feveid.member.repository;

import feveid.member.entity.MemberChange;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// Chỉ thêm (save) và đọc. Không viết hàm update/delete: DB báo lỗi (trigger V17)
public interface MemberChangeRepository extends JpaRepository<MemberChange, Long> {

    // Journey: cũ nhất trước. Lấy kèm người đổi trong cùng câu SELECT (tránh N+1)
    @EntityGraph(attributePaths = "changedBy")
    List<MemberChange> findByMemberIdOrderByChangedAtAscIdAsc(Long memberId);
}
