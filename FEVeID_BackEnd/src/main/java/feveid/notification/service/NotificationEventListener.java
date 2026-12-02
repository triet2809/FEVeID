package feveid.notification.service;

import feveid.account.enums.AccountRole;
import feveid.department.enums.DepartmentPosition;
import feveid.department.events.MemberDepartmentChangedEvent;
import feveid.event.events.EventCancelledEvent;
import feveid.event.events.EventFinalizedEvent;
import feveid.event.events.EventFinalizedEvent.PointAward;
import feveid.event.events.EventPublishedEvent;
import feveid.member.enums.MemberStatus;
import feveid.member.events.MemberRoleChangedEvent;
import feveid.member.events.MemberStatusChangedEvent;
import feveid.notification.enums.NotificationCategory;
import feveid.point.enums.PointTransactionType;
import feveid.point.events.PointsAdjustedEvent;
import feveid.proposal.enums.ProposalDecision;
import feveid.proposal.events.ProposalDecidedEvent;
import feveid.proposal.events.ProposalSubmittedEvent;
import feveid.shop.events.RedemptionCancelledByStaffEvent;
import feveid.shop.events.RedemptionDeliveredEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

// Biến các sự kiện nghiệp vụ (domain event) thành thông báo cho đúng người (Bài 17.3). TOÀN BỘ câu chữ thông báo
// nằm ở đây: các module điểm/shop/sự kiện/thành viên chỉ "phát sự kiện", không biết thông báo tồn tại.
//
// @EventListener chạy ĐỒNG BỘ ngay lúc publishEvent, trong CÙNG transaction với service phát nó. Nghiệp vụ rollback
// thì thông báo cũng mất; listener ném lỗi thì cả nghiệp vụ cũng rollback. (Email ở 17.4 sẽ nghe cùng các sự kiện này
// nhưng bằng @TransactionalEventListener(AFTER_COMMIT): chỉ gửi khi đã commit thật.)
@Component
@RequiredArgsConstructor
public class NotificationEventListener {

    // Tiêu đề thông báo tối đa 200 ký tự (V18); tên sự kiện/ban chèn vào tiêu đề có thể dài → cắt, không để lỗi DB
    // làm hỏng cả nghiệp vụ đang chạy
    static final int MAX_TITLE = 200;

    private final NotificationService notificationService;

    // ---------- Sự kiện ----------

    // Mỗi người được điểm nhận 1 thông báo. Cùng vai trò + cùng số điểm thì cùng câu chữ → gom thành 1 thông báo
    // nhiều người nhận (chốt sự kiện 50 người chỉ tạo vài thông báo, không phải 50)
    @EventListener
    public void onEventFinalized(EventFinalizedEvent event) {
        Map<PointAward, List<Long>> byAward = event.awards().stream()
                .collect(Collectors.groupingBy(a -> new PointAward(null, a.type(), a.points()),
                        LinkedHashMap::new,
                        Collectors.mapping(PointAward::memberId, Collectors.toList())));
        byAward.forEach((award, memberIds) -> {
            String what = "Bạn được %+d điểm (%s)".formatted(award.points(), roleLabel(award.type()));
            notificationService.notifyMembers(memberIds, NotificationCategory.EVENT,
                    what,
                    "%s từ sự kiện \"%s\".".formatted(what, event.eventName()),
                    "/app/points", false);
        });
    }

    @EventListener
    public void onEventCancelled(EventCancelledEvent event) {
        notificationService.notifyMembers(event.registeredMemberIds(), NotificationCategory.EVENT,
                clip("Sự kiện \"%s\" đã bị hủy".formatted(event.eventName())),
                "Sự kiện \"%s\" mà bạn đã đăng ký đã bị hủy. CLB xin lỗi vì sự bất tiện này.".formatted(event.eventName()),
                "/app/my-events", true);
    }

    @EventListener
    public void onEventPublished(EventPublishedEvent event) {
        notificationService.notifyClub(NotificationCategory.EVENT,
                clip("Sự kiện mới: " + event.eventName()),
                "CLB vừa công bố sự kiện \"%s\". Xem chi tiết và đăng ký ngay.".formatted(event.eventName()),
                "/events/" + event.eventId(), false);
    }

    // ---------- Thành viên ----------

    @EventListener
    public void onMemberStatusChanged(MemberStatusChangedEvent event) {
        if (isSelf(event.memberId(), event.actorMemberId())) {
            return;
        }
        boolean disqualified = event.to() == MemberStatus.DISQUALIFIED;
        String body = "Trạng thái của bạn đã đổi từ %s sang %s.".formatted(statusLabel(event.from()), statusLabel(event.to()));
        if (disqualified) {
            body += " Tài khoản của bạn đã bị khóa, vui lòng liên hệ HR nếu cần hỏi thêm.";
        }
        notificationService.notifyMembers(List.of(event.memberId()), NotificationCategory.MEMBER,
                "Trạng thái thành viên của bạn đã thay đổi", body, null, disqualified);
    }

    @EventListener
    public void onMemberRoleChanged(MemberRoleChangedEvent event) {
        notificationService.notifyMembers(List.of(event.memberId()), NotificationCategory.MEMBER,
                "Vai trò của bạn đã thay đổi",
                "Vai trò của bạn trong CLB đã đổi từ %s sang %s.".formatted(roleLabel(event.from()), roleLabel(event.to())),
                null, false);
    }

    // Vào ban / chuyển ban / đổi chức vụ / rút khỏi ban: 4 câu khác nhau
    @EventListener
    public void onMemberDepartmentChanged(MemberDepartmentChangedEvent event) {
        if (isSelf(event.memberId(), event.actorMemberId())) {
            return;
        }
        String title;
        String body;
        if (event.removed()) {
            title = "Bạn đã được rút khỏi ban";
            body = "Bạn không còn ở ban \"%s\" nữa.".formatted(event.previousDepartmentName());
        } else if (event.previousDepartmentName() == null) {
            title = "Bạn đã vào ban \"%s\" (%s)".formatted(event.departmentName(), positionLabel(event.position()));
            body = "Bạn đã được xếp vào ban \"%s\" với chức vụ %s.".formatted(event.departmentName(), positionLabel(event.position()));
        } else if (!event.previousDepartmentName().equals(event.departmentName())) {
            title = "Bạn được chuyển sang ban \"%s\" (%s)".formatted(event.departmentName(), positionLabel(event.position()));
            body = "Bạn được chuyển từ ban \"%s\" (%s) sang ban \"%s\" (%s)."
                    .formatted(event.previousDepartmentName(), positionLabel(event.previousPosition()),
                            event.departmentName(), positionLabel(event.position()));
        } else {
            title = "Chức vụ của bạn ở ban \"%s\" đã thay đổi".formatted(event.departmentName());
            body = "Chức vụ của bạn ở ban \"%s\" đã đổi từ %s thành %s."
                    .formatted(event.departmentName(), positionLabel(event.previousPosition()), positionLabel(event.position()));
        }
        notificationService.notifyMembers(List.of(event.memberId()), NotificationCategory.MEMBER,
                clip(title), body, null, false);
    }

    // ---------- Điểm ----------

    @EventListener
    public void onPointsAdjusted(PointsAdjustedEvent event) {
        if (isSelf(event.memberId(), event.actorMemberId())) {
            return;
        }
        String change = "%+d điểm".formatted(event.amount());
        notificationService.notifyMembers(List.of(event.memberId()), NotificationCategory.POINTS,
                "Điểm của bạn được điều chỉnh (%s)".formatted(change),
                "Điểm hoạt động của bạn được điều chỉnh %s (%s). Lý do: %s".formatted(change, event.termName(), event.reason()),
                "/app/points", false);
    }

    // ---------- Shop ----------

    @EventListener
    public void onRedemptionDelivered(RedemptionDeliveredEvent event) {
        if (isSelf(event.memberId(), event.actorMemberId())) {
            return;
        }
        notificationService.notifyMembers(List.of(event.memberId()), NotificationCategory.SHOP,
                "Quà của bạn đã được trao",
                "Món quà \"%s\" đã được trao cho bạn.".formatted(event.rewardName()),
                "/app/shop", false);
    }

    @EventListener
    public void onRedemptionCancelledByStaff(RedemptionCancelledByStaffEvent event) {
        notificationService.notifyMembers(List.of(event.memberId()), NotificationCategory.SHOP,
                "Lượt đổi quà của bạn đã bị hủy",
                "CLB đã hủy lượt đổi \"%s\" của bạn, %d điểm đã được hoàn lại.".formatted(event.rewardName(), event.pointsRefunded()),
                "/app/shop", false);
    }

    // ---------- Event Proposal (Bài 19) ----------

    @EventListener
    public void onProposalSubmitted(ProposalSubmittedEvent event) {
        String title = event.resubmitted()
                ? "Đề xuất đã chỉnh sửa: " + event.title()
                : "Đề xuất sự kiện mới: " + event.title();
        String body = event.resubmitted()
                ? "%s đã chỉnh sửa và gửi lại đề xuất \"%s\", chờ BCN duyệt.".formatted(event.proposerName(), event.title())
                : "%s vừa gửi đề xuất \"%s\", chờ BCN duyệt.".formatted(event.proposerName(), event.title());
        notificationService.notifyMembers(event.reviewerIds(), NotificationCategory.EVENT,
                clip(title), body, "/app/proposals/" + event.proposalId(), false);
    }

    @EventListener
    public void onProposalDecided(ProposalDecidedEvent event) {
        if (isSelf(event.proposerId(), event.reviewerId())) {
            return;
        }
        String title = switch (event.decision()) {
            case APPROVED -> "Đề xuất \"%s\" đã được duyệt".formatted(event.title());
            case REJECTED -> "Đề xuất \"%s\" không được duyệt".formatted(event.title());
            case REVISION_REQUIRED -> "Đề xuất \"%s\" cần chỉnh sửa".formatted(event.title());
        };
        String body = switch (event.decision()) {
            case APPROVED -> "BCN đã duyệt đề xuất của bạn và tạo bản nháp sự kiện; bạn là người phụ trách.";
            case REJECTED -> "BCN đã từ chối đề xuất của bạn.";
            case REVISION_REQUIRED -> "BCN yêu cầu bạn chỉnh sửa rồi gửi lại đề xuất.";
        };
        if (event.feedback() != null) {
            body += " Nhận xét: " + event.feedback();
        }
        notificationService.notifyMembers(List.of(event.proposerId()), NotificationCategory.EVENT,
                clip(title), body, "/app/proposals/" + event.proposalId(),
                event.decision() != ProposalDecision.APPROVED);
    }

    // ---------- helpers ----------

    // Người bấm cũng là người bị tác động (vd HR tự đổi điểm của mình): họ vừa làm, khỏi báo lại
    private static boolean isSelf(Long memberId, Long actorMemberId) {
        return memberId != null && memberId.equals(actorMemberId);
    }

    private static String clip(String title) {
        return title.length() <= MAX_TITLE ? title : title.substring(0, MAX_TITLE - 1) + "…";
    }

    private static String roleLabel(PointTransactionType type) {
        return switch (type) {
            case ORGANIZE -> "Tổ chức";
            case SUPPORT -> "Hỗ trợ";
            case ATTEND -> "Tham gia";
            default -> type.name();   // ADJUSTMENT/REDEEM/REFUND không phát từ chốt sự kiện
        };
    }

    private static String roleLabel(AccountRole role) {
        return switch (role) {
            case MEMBER -> "Thành viên";
            case HR -> "HR";
            case PRESIDENT -> "Ban Chủ nhiệm";
        };
    }

    // Cùng nhãn với frontend (members/memberLabels.ts)
    private static String statusLabel(MemberStatus status) {
        return switch (status) {
            case CTV -> "Cộng tác viên";
            case ACTIVE -> "Đang hoạt động";
            case INACTIVE -> "Tạm nghỉ";
            case DISQUALIFIED -> "Đã loại";
        };
    }

    private static String positionLabel(DepartmentPosition position) {
        return switch (position) {
            case LEADER -> "Trưởng ban";
            case VICE_LEADER -> "Phó ban";
            case MEMBER -> "Thành viên";
        };
    }
}
