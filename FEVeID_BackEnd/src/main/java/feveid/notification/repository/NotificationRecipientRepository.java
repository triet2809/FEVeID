package feveid.notification.repository;

import feveid.notification.entity.NotificationRecipient;
import feveid.notification.entity.NotificationRecipientId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface NotificationRecipientRepository extends JpaRepository<NotificationRecipient, NotificationRecipientId> {

    // ---------- Hộp thư của một người (mới nhất trước). JOIN FETCH chỉ qua quan hệ ManyToOne nên phân trang ở DB ----------

    @Query(value = """
            SELECT r FROM NotificationRecipient r
            JOIN FETCH r.notification n
            LEFT JOIN FETCH n.createdBy
            WHERE r.id.memberId = :memberId
            ORDER BY n.createdAt DESC, n.id DESC
            """,
            countQuery = "SELECT COUNT(r) FROM NotificationRecipient r WHERE r.id.memberId = :memberId")
    Page<NotificationRecipient> findInbox(@Param("memberId") Long memberId, Pageable pageable);

    @Query(value = """
            SELECT r FROM NotificationRecipient r
            JOIN FETCH r.notification n
            LEFT JOIN FETCH n.createdBy
            WHERE r.id.memberId = :memberId AND r.readAt IS NULL
            ORDER BY n.createdAt DESC, n.id DESC
            """,
            countQuery = "SELECT COUNT(r) FROM NotificationRecipient r WHERE r.id.memberId = :memberId AND r.readAt IS NULL")
    Page<NotificationRecipient> findUnreadInbox(@Param("memberId") Long memberId, Pageable pageable);

    long countByIdMemberIdAndReadAtIsNull(Long memberId);

    // Đọc hết bằng MỘT câu UPDATE (không tải từng dòng lên rồi sửa)
    @Modifying
    @Query("UPDATE NotificationRecipient r SET r.readAt = :now WHERE r.id.memberId = :memberId AND r.readAt IS NULL")
    int markAllRead(@Param("memberId") Long memberId, @Param("now") Instant now);

    // ---------- Tạo người nhận hàng loạt: mỗi scope MỘT câu INSERT ... SELECT, không lặp từng người trong Java.
    // flushAutomatically: ghi dòng thông báo xuống DB trước khi chạy câu native (khóa ngoại) ----------

    // CLUB: mọi thành viên chưa bị loại
    @Modifying(flushAutomatically = true)
    @Query(value = """
            INSERT INTO notification_recipients (notification_id, member_id)
            SELECT CAST(:notificationId AS BIGINT), m.id FROM members m
            WHERE m.member_status <> 'DISQUALIFIED'
            """, nativeQuery = true)
    int insertForClub(@Param("notificationId") Long notificationId);

    // DEPARTMENT: người đang ở các ban đó (dòng ban còn mở). DISTINCT vì thông báo gửi nhiều ban
    @Modifying(flushAutomatically = true)
    @Query(value = """
            INSERT INTO notification_recipients (notification_id, member_id)
            SELECT DISTINCT CAST(:notificationId AS BIGINT), dm.member_id FROM department_memberships dm
            WHERE dm.end_date IS NULL AND dm.department_id IN (:departmentIds)
            """, nativeQuery = true)
    int insertForDepartments(@Param("notificationId") Long notificationId,
                             @Param("departmentIds") Collection<Long> departmentIds);

    // PERSONAL: đúng những người được chỉ định (id không tồn tại tự bị bỏ qua)
    @Modifying(flushAutomatically = true)
    @Query(value = """
            INSERT INTO notification_recipients (notification_id, member_id)
            SELECT CAST(:notificationId AS BIGINT), m.id FROM members m
            WHERE m.id IN (:memberIds)
            """, nativeQuery = true)
    int insertForMembers(@Param("notificationId") Long notificationId,
                         @Param("memberIds") Collection<Long> memberIds);

    // ---------- Trang "Đã gửi": số người nhận / đã đọc của nhiều thông báo trong 1 câu GROUP BY ----------

    // COUNT(r.readAt) chỉ đếm dòng readAt khác NULL
    @Query("""
            SELECT r.id.notificationId AS notificationId, COUNT(r) AS recipientCount, COUNT(r.readAt) AS readCount
            FROM NotificationRecipient r
            WHERE r.id.notificationId IN :ids
            GROUP BY r.id.notificationId
            """)
    List<CountRow> countByNotification(@Param("ids") Collection<Long> ids);

    // Email (Bài 17.4): địa chỉ của mọi người nhận một thông báo, kể cả người đã bị loại (tài khoản bị khóa không
    // đăng nhập được, nên email là cách duy nhất họ biết vd "bạn đã bị loại"). Không có quan hệ JPA từ dòng người nhận
    // sang member nên nối bằng điều kiện id
    @Query("""
            SELECT a.email FROM NotificationRecipient r, Member m JOIN m.account a
            WHERE r.id.notificationId = :notificationId AND m.id = r.id.memberId
            ORDER BY a.email
            """)
    List<String> findRecipientEmails(@Param("notificationId") Long notificationId);

    interface CountRow {
        Long getNotificationId();

        long getRecipientCount();

        long getReadCount();
    }
}
