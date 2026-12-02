package feveid.dashboard.service.impl;

import feveid.common.exception.ForbiddenException;
import feveid.dashboard.dto.ClubDashboardResponse;
import feveid.dashboard.dto.ClubDashboardResponse.DepartmentCount;
import feveid.dashboard.dto.DashboardEvent;
import feveid.dashboard.dto.DepartmentDashboardResponse;
import feveid.dashboard.dto.DepartmentDashboardResponse.Activity;
import feveid.dashboard.dto.MemberStatusCount;
import feveid.dashboard.dto.MyDashboardResponse;
import feveid.dashboard.dto.MyDashboardResponse.CurrentDepartment;
import feveid.dashboard.service.DashboardService;
import feveid.department.entity.Department;
import feveid.department.entity.DepartmentMembership;
import feveid.department.repository.DepartmentMembershipRepository;
import feveid.department.repository.DepartmentRepository;
import feveid.event.entity.Event;
import feveid.event.enums.EventPublication;
import feveid.event.enums.EventStatus;
import feveid.event.repository.EventRepository;
import feveid.event.schedule.CurrentStatus;
import feveid.event.schedule.EventStatusCalculator;
import feveid.journey.dto.JourneyResponse;
import feveid.journey.dto.JourneyResponse.EventEntry;
import feveid.journey.dto.TimelineItem;
import feveid.journey.service.JourneyService;
import feveid.member.entity.Member;
import feveid.member.enums.MemberStatus;
import feveid.member.repository.MemberRepository;
import feveid.point.dto.LeaderboardEntryResponse;
import feveid.point.enums.PointTransactionType;
import feveid.point.repository.PointTransactionRepository;
import feveid.point.service.PointService;
import feveid.proposal.enums.ProposalFilter;
import feveid.proposal.repository.EventProposalRepository;
import feveid.registration.entity.Registration;
import feveid.registration.enums.RegistrationStatus;
import feveid.registration.repository.RegistrationRepository;
import feveid.term.entity.Term;
import feveid.term.repository.TermRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

// Chỉ ĐỌC và GHÉP số liệu từ các module khác; dùng lại JourneyService (hoạt động gần đây) và
// PointService (bảng xếp hạng) thay vì viết lại logic của chúng
@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    public static final String NOT_A_MANAGER = "Bạn không phải Trưởng ban hay Phó ban của ban nào";
    static final int RECENT_ACTIVITY_LIMIT = 5;
    static final int TOP_MEMBERS_LIMIT = 5;

    private final JourneyService journeyService;
    private final PointService pointService;
    private final MemberRepository memberRepository;
    private final DepartmentRepository departmentRepository;
    private final DepartmentMembershipRepository membershipRepository;
    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final PointTransactionRepository pointTransactionRepository;
    private final TermRepository termRepository;
    private final EventProposalRepository proposalRepository;
    private final Clock clock;

    // ---------- Member ----------

    @Override
    @Transactional(readOnly = true)
    public MyDashboardResponse getMyDashboard(String email) {
        // Hành trình đã có sẵn ban hiện tại, các sự kiện đã tham gia và timeline → khỏi query lại
        JourneyResponse journey = journeyService.getMyJourney(email);
        Long memberId = journey.memberId();

        CurrentDepartment department = journey.departments().stream()
                .filter(stint -> stint.endDate() == null)
                .findFirst()
                .map(stint -> new CurrentDepartment(stint.departmentId(), stint.departmentName(), stint.position()))
                .orElse(null);

        Map<PointTransactionType, Long> byRole = journey.events().stream()
                .collect(Collectors.groupingBy(EventEntry::role, Collectors.counting()));

        Optional<Term> term = currentTerm();
        long termPoints = term.map(t -> pointTransactionRepository.balanceOf(memberId, t.getId())).orElse(0L);

        // Timeline xếp cũ → mới; lấy 5 mốc cuối rồi đảo lại cho mới nhất lên đầu
        List<TimelineItem> timeline = journey.timeline();
        List<TimelineItem> recent = new ArrayList<>(
                timeline.subList(Math.max(0, timeline.size() - RECENT_ACTIVITY_LIMIT), timeline.size()));
        Collections.reverse(recent);

        return new MyDashboardResponse(
                department,
                journey.events().size(),
                byRole.getOrDefault(PointTransactionType.ORGANIZE, 0L).intValue(),
                byRole.getOrDefault(PointTransactionType.SUPPORT, 0L).intValue(),
                byRole.getOrDefault(PointTransactionType.ATTEND, 0L).intValue(),
                term.map(Term::getName).orElse(null),
                termPoints,
                pointTransactionRepository.lifetimeOf(memberId, PointTransactionType.SHOP),
                myUpcomingEvents(memberId),
                recent);
    }

    // Đăng ký còn hiệu lực (giữ chỗ / đã xác nhận / đã check-in) ở sự kiện chưa kết thúc
    private List<DashboardEvent> myUpcomingEvents(Long memberId) {
        Instant now = Instant.now(clock);
        return registrationRepository.findByMemberIdOrderByCreatedAtDescIdDesc(memberId).stream()
                .filter(r -> RegistrationStatus.ACTIVE.contains(r.getStatus()))
                .map(Registration::getEvent)
                .map(event -> DashboardEvent.from(event, statusOf(event, now)))
                .filter(e -> e.status() == EventStatus.UPCOMING || e.status() == EventStatus.ONGOING)
                .sorted(Comparator.comparing(DashboardEvent::startsAt))
                .toList();
    }

    // ---------- Trưởng / Phó ban ----------

    @Override
    @Transactional(readOnly = true)
    public DepartmentDashboardResponse getMyDepartmentDashboard(String email) {
        Department department = membershipRepository.findByMemberAccountEmailAndEndDateIsNull(email)
                .filter(m -> m.getPosition().isManager())
                .map(DepartmentMembership::getDepartment)
                .orElseThrow(() -> new ForbiddenException(NOT_A_MANAGER));

        List<Member> members = membershipRepository.findByDepartmentIdAndEndDateIsNull(department.getId()).stream()
                .map(DepartmentMembership::getMember)
                .toList();
        List<Long> memberIds = members.stream().map(Member::getId).toList();

        Map<MemberStatus, Long> counts = members.stream()
                .collect(Collectors.groupingBy(Member::getMemberStatus, Collectors.counting()));

        Optional<Term> term = currentTerm();
        // Người gọi là Trưởng/Phó ban nên ban có ít nhất 1 người → memberIds không rỗng (IN () là lỗi SQL)
        long membersInEvents = term
                .map(t -> pointTransactionRepository.countMembersWithTypeInTerm(
                        memberIds, t.getId(), PointTransactionType.EVENT))
                .orElse(0L);

        List<Activity> recent = pointTransactionRepository
                .findTop10ByMemberIdInAndTypeInOrderByCreatedAtDescIdDesc(memberIds, PointTransactionType.EVENT)
                .stream()
                .map(t -> new Activity(t.getMember().getId(), t.getMember().getFullName(),
                        t.getEvent().getId(), t.getEvent().getName(), t.getType(), t.getAmount(), t.getCreatedAt()))
                .toList();

        return new DepartmentDashboardResponse(
                department.getId(),
                department.getName(),
                members.size(),
                allStatuses(counts),
                term.map(Term::getName).orElse(null),
                membersInEvents,
                recent);
    }

    // ---------- HR / BCN ----------

    @Override
    @Transactional(readOnly = true)
    public ClubDashboardResponse getClubDashboard() {
        Map<MemberStatus, Long> counts = memberRepository.countByStatus().stream()
                .collect(Collectors.toMap(MemberRepository.StatusCountRow::getStatus,
                        MemberRepository.StatusCountRow::getCount));
        long totalMembers = counts.values().stream().mapToLong(Long::longValue).sum();

        // Query đếm chỉ có ban có người → ghép với danh sách mọi ban để ban trống hiện 0
        Map<Long, Long> perDepartment = membershipRepository.countCurrentByDepartment().stream()
                .collect(Collectors.toMap(DepartmentMembershipRepository.DepartmentCountRow::getDepartmentId,
                        DepartmentMembershipRepository.DepartmentCountRow::getCount));
        List<DepartmentCount> byDepartment = departmentRepository.findAllByOrderByNameAsc().stream()
                .map(d -> new DepartmentCount(d.getId(), d.getName(), perDepartment.getOrDefault(d.getId(), 0L)))
                .toList();
        long inDepartments = perDepartment.values().stream().mapToLong(Long::longValue).sum();
        long notDisqualified = totalMembers - counts.getOrDefault(MemberStatus.DISQUALIFIED, 0L);

        // Trạng thái sự kiện không lưu DB (tính từ lịch) → lấy mọi sự kiện đã công bố rồi tính trong Java.
        // CLB chỉ vài chục sự kiện mỗi năm nên không đáng lo
        Instant now = Instant.now(clock);
        List<Event> published = eventRepository.findAllByPublication(EventPublication.PUBLISHED);
        Map<EventStatus, List<DashboardEvent>> byStatus = published.stream()
                .map(event -> DashboardEvent.from(event, statusOf(event, now)))
                .sorted(Comparator.comparing(DashboardEvent::startsAt))
                .collect(Collectors.groupingBy(DashboardEvent::status));

        Optional<Term> term = currentTerm();
        List<LeaderboardEntryResponse> top = term
                .map(t -> pointService.getLeaderboard(t.getId()).stream().limit(TOP_MEMBERS_LIMIT).toList())
                .orElse(List.of());

        return new ClubDashboardResponse(
                totalMembers,
                allStatuses(counts),
                byDepartment,
                notDisqualified - inDepartments,
                byDepartment.size(),
                published.size(),
                byStatus.getOrDefault(EventStatus.ONGOING, List.of()),
                byStatus.getOrDefault(EventStatus.UPCOMING, List.of()),
                term.map(Term::getName).orElse(null),
                top,
                proposalRepository.countByStatusIn(ProposalFilter.PENDING.statuses()));
    }

    // ---------- dùng chung ----------

    // Đủ 4 trạng thái theo thứ tự enum, trạng thái không ai có thì 0 (frontend khỏi tự bù)
    private static List<MemberStatusCount> allStatuses(Map<MemberStatus, Long> counts) {
        Map<MemberStatus, Long> full = new EnumMap<>(MemberStatus.class);
        for (MemberStatus status : MemberStatus.values()) {
            full.put(status, counts.getOrDefault(status, 0L));
        }
        return full.entrySet().stream()
                .map(e -> new MemberStatusCount(e.getKey(), e.getValue()))
                .toList();
    }

    private static CurrentStatus statusOf(Event event, Instant now) {
        return EventStatusCalculator.compute(event.getPublication(), event.phaseSlots(), now);
    }

    // Kỳ chứa hôm nay (giờ VN). Chỉ đọc nên không tự tạo kỳ (khác getOrCreateContaining khi ghi điểm)
    private Optional<Term> currentTerm() {
        return termRepository.findContaining(LocalDate.now(clock));
    }
}
