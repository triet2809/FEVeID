package feveid.member.repository;

import feveid.account.enums.AccountRole;
import feveid.member.entity.Member;
import feveid.member.enums.MemberStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {
    Optional<Member> findByAccountId(Long accountId);
    boolean existsByStudentCode(String studentCode);
    Optional<Member> findByAccountEmail(String email);

    // SELECT ... FOR UPDATE trên dòng thành viên. Sổ cái điểm không có dòng "ví" để khóa, nên mọi thao tác
    // có thể TRỪ điểm (điều chỉnh, đổi quà) khóa dòng member trước rồi mới tính số dư (Bài 12.4)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM Member m WHERE m.id = :id")
    Optional<Member> findByIdForUpdate(@Param("id") Long id);

    // Lọc các id có thật (thông báo cá nhân của hệ thống bỏ qua id không tồn tại) mà không tải cả Member
    @Query("SELECT m.id FROM Member m WHERE m.id IN :ids")
    List<Long> findExistingIds(@Param("ids") Collection<Long> ids);

    // Id những người có role này và chưa bị loại (vd báo cho mọi BCN khi có đề xuất mới, Bài 19)
    @Query("""
            SELECT m.id FROM Member m
            WHERE m.account.role = :role AND m.memberStatus <> feveid.member.enums.MemberStatus.DISQUALIFIED
            """)
    List<Long> findActiveIdsByRole(@Param("role") AccountRole role);

    @EntityGraph(attributePaths = "account")
    List<Member> findAllByOrderByFullNameAsc();
    @EntityGraph(attributePaths = "account")
    List<Member> findByMemberStatusOrderByFullName(MemberStatus status);

    // Dashboard: số thành viên theo từng trạng thái trong 1 câu GROUP BY (trạng thái không ai có thì không có dòng)
    @Query("SELECT m.memberStatus AS status, COUNT(m) AS count FROM Member m GROUP BY m.memberStatus")
    List<StatusCountRow> countByStatus();

    // Projection: Spring Data tạo object có các getter này từ các cột "AS ..."
    interface StatusCountRow {
        MemberStatus getStatus();

        long getCount();
    }
}
