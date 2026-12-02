package feveid.registration.repository;

import feveid.registration.entity.Registration;
import feveid.registration.enums.RegistrationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RegistrationRepository extends JpaRepository<Registration, Long> {

    // SELECT count(*) FROM registrations WHERE event_id = ? AND status IN (...)
    long countByEventIdAndStatusIn(Long eventId, Collection<RegistrationStatus> statuses);

    boolean existsByEventIdAndMemberIdAndStatusIn(Long eventId, Long memberId,
                                                  Collection<RegistrationStatus> statuses);

    // IgnoreCase: "An@Gmail.com" và "an@gmail.com" là cùng một email (khớp unique index lower(guest_email) ở V10)
    boolean existsByEventIdAndGuestEmailIgnoreCaseAndStatusIn(Long eventId, String guestEmail,
                                                              Collection<RegistrationStatus> statuses);

    // "Sự kiện của tôi": lấy kèm sự kiện + lịch (để tính trạng thái) trong 1 câu SELECT, tránh N+1
    @EntityGraph(attributePaths = {"event", "event.phases"})
    List<Registration> findByMemberIdOrderByCreatedAtDescIdDesc(Long memberId);

    // Danh sách cho HR: lấy kèm hồ sơ + tài khoản (email) của member; dòng của khách thì member = null
    @EntityGraph(attributePaths = {"member", "member.account"})
    List<Registration> findByEventIdOrderByCreatedAtAscIdAsc(Long eventId);

    // Chỉ tìm đăng ký của chính member đó: của người khác thì coi như không có (404)
    Optional<Registration> findByIdAndMemberId(Long id, Long memberId);

    // Đăng ký còn hiệu lực của member ở sự kiện: tối đa 1 dòng nhờ unique index một phần ở V10
    Optional<Registration> findByEventIdAndMemberIdAndStatusIn(Long eventId, Long memberId,
                                                               Collection<RegistrationStatus> statuses);

    // Check-in tay: đăng ký phải thuộc đúng sự kiện trên URL, không thì coi như không có (404)
    Optional<Registration> findByIdAndEventId(Long id, Long eventId);

    long countByEventIdAndStatus(Long eventId, RegistrationStatus status);

    // Sinh mã thanh toán mới: trùng mã cũ (rất hiếm) thì sinh lại (Bài 18.1)
    boolean existsByPaymentCode(String paymentCode);

    // Khách hỏi trạng thái thanh toán (Bài 18.5): chỉ đọc nên không khóa. Mã phải thuộc đúng sự kiện trên URL
    Optional<Registration> findByPaymentCodeAndEventId(String paymentCode, Long eventId);

    // ---------- Webhook thanh toán (Bài 18.2) ----------

    // SELECT ... FOR UPDATE theo mã thanh toán: webhook xác nhận và member bấm Hủy cùng lúc thì một bên phải ĐỢI
    // bên kia commit rồi đọc lại trạng thái mới nhất (không thì bên commit sau ghi đè bên trước: lost update)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Registration r WHERE r.paymentCode = :code")
    Optional<Registration> findByPaymentCodeForUpdate(@Param("code") String code);

    // Như findByIdAndMemberId nhưng khóa dòng, dùng cho cancel() (khóa cùng dòng với webhook)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Registration r WHERE r.id = :id AND r.member.id = :memberId")
    Optional<Registration> findByIdAndMemberIdForUpdate(@Param("id") Long id, @Param("memberId") Long memberId);

    // ---------- Hết hạn giữ chỗ (Bài 18.3) ----------

    @Modifying
    @Query("""
            UPDATE Registration r SET r.status = feveid.registration.enums.RegistrationStatus.EXPIRED
            WHERE r.status = feveid.registration.enums.RegistrationStatus.PENDING_PAYMENT
              AND r.paymentExpiresAt <= :now
            """)
    // Chuyển mọi đăng ký PENDING_PAYMENT có payment_expires_at <= now sang EXPIRED bằng MỘT câu UPDATE, trả về số
    // dòng đã đổi. Điều kiện status nằm NGAY TRONG WHERE: Postgres khóa từng dòng rồi kiểm tra lại WHERE trên bản
    // mới nhất, nên dòng webhook vừa xác nhận (CONFIRMED) tự bị bỏ qua. "<=": đúng giờ hạn là đã hết hạn
    int expireOverdue(@Param("now") Instant now);

    // ---------- Email xác nhận thanh toán (Bài 18.4) ----------

    // Đọc trên luồng gửi mail (ngoài transaction của request): lấy kèm sự kiện + lịch (giờ bắt đầu) + email member
    @EntityGraph(attributePaths = {"event", "event.phases", "member", "member.account"})
    Optional<Registration> findWithDetailsById(Long id);

    // ---------- Chốt sự kiện (Bài 13.2) ----------

    // Member (không phải khách) có trạng thái này ở sự kiện, kèm hồ sơ member
    @EntityGraph(attributePaths = "member")
    List<Registration> findByEventIdAndStatusAndMemberIsNotNullOrderByIdAsc(Long eventId, RegistrationStatus status);

    // Khách đã check-in: có mặt nhưng không có tài khoản nên không được điểm
    long countByEventIdAndStatusAndMemberIsNull(Long eventId, RegistrationStatus status);

    // Thành viên (có tài khoản) còn đăng ký hiệu lực ở một sự kiện, để báo khi sự kiện bị hủy. Khách (member null) bỏ qua
    @Query("""
            SELECT DISTINCT r.member.id FROM Registration r
            WHERE r.event.id = :eventId AND r.member IS NOT NULL AND r.status IN :statuses
            """)
    List<Long> findMemberIdsByEventIdAndStatusIn(@Param("eventId") Long eventId,
                                                 @Param("statuses") Collection<RegistrationStatus> statuses);

    // CONFIRMED mà chưa check-in -> NO_SHOW (requirements 6.1). 1 câu UPDATE cho cả sự kiện, chạy ngay khi gọi.
    // flushAutomatically: ghi các thay đổi đang chờ (điểm, finalized_at) xuống DB trước câu UPDATE này
    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE Registration r SET r.status = feveid.registration.enums.RegistrationStatus.NO_SHOW
            WHERE r.event.id = :eventId AND r.status = feveid.registration.enums.RegistrationStatus.CONFIRMED
            """)
    int markNoShow(@Param("eventId") Long eventId);
}
