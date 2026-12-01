package feveid.point.repository;

import feveid.point.entity.PointTransaction;
import feveid.point.enums.PointTransactionType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

// Chỉ có hàm thêm (save) và đọc. Đừng viết hàm update/delete ở đây: DB sẽ báo lỗi (trigger V12)
public interface PointTransactionRepository extends JpaRepository<PointTransaction, Long> {

    // Số dư của một kỳ = tổng mọi giao dịch của kỳ đó. COALESCE: chưa có giao dịch nào thì SUM trả NULL -> 0
    @Query("""
            SELECT COALESCE(SUM(t.amount), 0) FROM PointTransaction t
            WHERE t.member.id = :memberId AND t.term.id = :termId
            """)
    long balanceOf(@Param("memberId") Long memberId, @Param("termId") Long termId);

    // Tổng điểm trọn đời: mọi kỳ, bỏ giao dịch shop (đổi quà không làm giảm "điểm đã kiếm được")
    @Query("""
            SELECT COALESCE(SUM(t.amount), 0) FROM PointTransaction t
            WHERE t.member.id = :memberId AND t.type NOT IN :excluded
            """)
    long lifetimeOf(@Param("memberId") Long memberId,
                    @Param("excluded") Collection<PointTransactionType> excluded);

    // Lịch sử, mới nhất trước. Lấy kèm kỳ, sự kiện, người ghi, quà đã đổi trong 1 câu SELECT (tránh N+1)
    @EntityGraph(attributePaths = {"term", "event", "createdBy", "redemption.reward"})
    List<PointTransaction> findByMemberIdOrderByCreatedAtDescIdDesc(Long memberId);

    // Personal Journey: các sự kiện một người đã tham gia (types = PointTransactionType.EVENT).
    // Lấy kèm sự kiện + lịch giai đoạn (để biết giờ kết thúc) + kỳ trong 1 câu SELECT
    @EntityGraph(attributePaths = {"event", "event.phases", "term"})
    List<PointTransaction> findByMemberIdAndTypeInOrderByCreatedAtAscIdAsc(
            Long memberId, Collection<PointTransactionType> types);

    // Điểm đã phát khi chốt một sự kiện (ORGANIZE/SUPPORT/ATTEND), kèm member để hiện tên
    @EntityGraph(attributePaths = {"member", "term"})
    List<PointTransaction> findByEventIdOrderByIdAsc(Long eventId);

    // Bảng xếp hạng một kỳ (requirements 11.4): tổng điểm KIẾM ĐƯỢC trong kỳ (bỏ giao dịch shop: đổi quà nhiều
    // không làm tụt hạng). Một câu GROUP BY cho cả CLB thay vì tính từng người. Chỉ người có tổng > 0.
    // Cùng điểm thì xếp theo tên cho ổn định (thứ hạng bằng nhau do service tính)
    @Query("""
            SELECT t.member.id AS memberId, t.member.fullName AS fullName, t.member.studentCode AS studentCode,
                   SUM(t.amount) AS points
            FROM PointTransaction t
            WHERE t.term.id = :termId AND t.type NOT IN :excluded
            GROUP BY t.member.id, t.member.fullName, t.member.studentCode
            HAVING SUM(t.amount) > 0
            ORDER BY SUM(t.amount) DESC, t.member.fullName ASC
            """)
    List<LeaderboardRow> leaderboardOfTerm(@Param("termId") Long termId,
                                           @Param("excluded") Collection<PointTransactionType> excluded);

    // Như trên nhưng mọi kỳ = tổng điểm trọn đời (khớp lifetimeOf)
    @Query("""
            SELECT t.member.id AS memberId, t.member.fullName AS fullName, t.member.studentCode AS studentCode,
                   SUM(t.amount) AS points
            FROM PointTransaction t
            WHERE t.type NOT IN :excluded
            GROUP BY t.member.id, t.member.fullName, t.member.studentCode
            HAVING SUM(t.amount) > 0
            ORDER BY SUM(t.amount) DESC, t.member.fullName ASC
            """)
    List<LeaderboardRow> leaderboardLifetime(@Param("excluded") Collection<PointTransactionType> excluded);

    // Dashboard ban: bao nhiêu người (trong danh sách) có tham gia ít nhất 1 sự kiện đã chốt của kỳ.
    // DISTINCT: một người tham gia 3 sự kiện vẫn chỉ đếm 1
    @Query("""
            SELECT COUNT(DISTINCT t.member.id) FROM PointTransaction t
            WHERE t.term.id = :termId AND t.type IN :types AND t.member.id IN :memberIds
            """)
    long countMembersWithTypeInTerm(@Param("memberIds") Collection<Long> memberIds,
                                    @Param("termId") Long termId,
                                    @Param("types") Collection<PointTransactionType> types);

    // Dashboard ban: hoạt động gần đây = các dòng điểm sự kiện mới ghi nhất của thành viên ban.
    // Chỉ JOIN quan hệ ManyToOne (member, event): JOIN thêm danh sách (event.phases) mà kèm giới hạn Top10
    // thì Hibernate phải tải hết rồi cắt trong bộ nhớ
    @EntityGraph(attributePaths = {"member", "event"})
    List<PointTransaction> findTop10ByMemberIdInAndTypeInOrderByCreatedAtDescIdDesc(
            Collection<Long> memberIds, Collection<PointTransactionType> types);

    // Projection: Spring Data tạo object có các getter này từ các cột "AS ..."
    interface LeaderboardRow {
        Long getMemberId();

        String getFullName();

        String getStudentCode();

        long getPoints();
    }
}
