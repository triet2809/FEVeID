package feveid.journey.service.impl;

import feveid.common.exception.NotFoundException;
import feveid.department.repository.DepartmentMembershipRepository;
import feveid.event.enums.PhaseKind;
import feveid.journey.dto.JourneyResponse;
import feveid.journey.dto.JourneyResponse.ChangeEntry;
import feveid.journey.dto.JourneyResponse.DepartmentStint;
import feveid.journey.dto.JourneyResponse.EventEntry;
import feveid.journey.service.JourneyService;
import feveid.journey.service.JourneyTimeline;
import feveid.member.entity.Member;
import feveid.member.repository.MemberChangeRepository;
import feveid.member.repository.MemberRepository;
import feveid.point.entity.PointTransaction;
import feveid.point.enums.PointTransactionType;
import feveid.point.repository.PointTransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

// Gom dữ liệu từ 4 nơi (mỗi nơi 1 câu SELECT) rồi giao cho JourneyTimeline.build gộp thành timeline.
// Service chỉ ĐỌC và ĐỔI KIỂU (entity -> record); logic gộp/sắp xếp nằm ở hàm thuần để test không cần DB
@Service
@RequiredArgsConstructor
public class JourneyServiceImpl implements JourneyService {

    public static final String MEMBER_NOT_FOUND = "Không tìm thấy thành viên";

    private final MemberRepository memberRepository;
    private final DepartmentMembershipRepository membershipRepository;
    private final MemberChangeRepository memberChangeRepository;
    private final PointTransactionRepository pointTransactionRepository;

    @Override
    @Transactional(readOnly = true)
    public JourneyResponse getMyJourney(String email) {
        return journeyOf(memberRepository.findByAccountEmail(email)
                .orElseThrow(() -> new NotFoundException(MEMBER_NOT_FOUND)));
    }

    @Override
    @Transactional(readOnly = true)
    public JourneyResponse getMemberJourney(Long memberId) {
        return journeyOf(memberRepository.findById(memberId)
                .orElseThrow(() -> new NotFoundException(MEMBER_NOT_FOUND)));
    }

    private JourneyResponse journeyOf(Member member) {
        Long id = member.getId();

        List<DepartmentStint> departments = membershipRepository.findByMemberIdOrderByStartDateAscIdAsc(id).stream()
                .map(m -> new DepartmentStint(m.getDepartment().getId(), m.getDepartment().getName(),
                        m.getPosition(), m.getStartDate(), m.getEndDate()))
                .toList();

        List<ChangeEntry> changes = memberChangeRepository.findByMemberIdOrderByChangedAtAscIdAsc(id).stream()
                .map(c -> new ChangeEntry(c.getType(), c.getFromValue(), c.getToValue(), c.getChangedAt(),
                        c.getChangedBy() == null ? null : c.getChangedBy().getFullName()))
                .toList();

        List<EventEntry> events = pointTransactionRepository
                .findByMemberIdAndTypeInOrderByCreatedAtAscIdAsc(id, PointTransactionType.EVENT).stream()
                .map(JourneyServiceImpl::toEventEntry)
                .sorted(Comparator.comparing(EventEntry::endedAt))
                .toList();

        return new JourneyResponse(
                id,
                member.getFullName(),
                member.getJoinedAt(),
                member.getAccount().getRole(),
                member.getMemberStatus(),
                departments,
                changes,
                events,
                JourneyTimeline.build(member.getJoinedAt(), departments, changes, events));
    }

    // Ngày của sự kiện = lúc kết thúc (giai đoạn COMPLETED). Sự kiện đã chốt luôn có lịch;
    // phòng hờ dữ liệu cũ không có thì lấy lúc chốt (lúc ghi dòng điểm)
    private static EventEntry toEventEntry(PointTransaction t) {
        Instant endedAt = t.getEvent().firstStartOf(PhaseKind.COMPLETED);
        return new EventEntry(
                t.getEvent().getId(),
                t.getEvent().getName(),
                t.getType(),
                t.getAmount(),
                t.getTerm().getName(),
                endedAt != null ? endedAt : t.getCreatedAt());
    }
}
