package feveid.proposal.service.impl;

import feveid.account.enums.AccountRole;
import feveid.common.exception.BadRequestException;
import feveid.common.exception.ConflictException;
import feveid.common.exception.NotFoundException;
import feveid.department.entity.Department;
import feveid.department.repository.DepartmentRepository;
import feveid.event.entity.Event;
import feveid.event.entity.EventPhase;
import feveid.event.entity.EventStaff;
import feveid.event.enums.PhaseKind;
import feveid.event.enums.StaffRole;
import feveid.event.repository.EventRepository;
import feveid.event.repository.EventStaffRepository;
import feveid.member.entity.Member;
import feveid.member.repository.MemberRepository;
import feveid.proposal.dto.ProposalDecisionRequest;
import feveid.proposal.dto.ProposalRequest;
import feveid.proposal.dto.ProposalResponse;
import feveid.proposal.dto.ProposalSummaryResponse;
import feveid.proposal.entity.EventProposal;
import feveid.proposal.entity.ProposalReview;
import feveid.proposal.enums.ProposalDecision;
import feveid.proposal.enums.ProposalFilter;
import feveid.proposal.enums.ProposalStatus;
import feveid.proposal.events.ProposalDecidedEvent;
import feveid.proposal.events.ProposalSubmittedEvent;
import feveid.proposal.repository.EventProposalRepository;
import feveid.proposal.repository.ProposalReviewRepository;
import feveid.proposal.service.ProposalService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProposalServiceImpl implements ProposalService {
    public static final String MEMBER_NOT_FOUND = "Không tìm thấy hồ sơ thành viên";
    public static final String PROPOSAL_NOT_FOUND = "Không tìm thấy đề xuất";
    public static final String DEPARTMENT_NOT_FOUND = "Ban phụ trách không tồn tại";
    public static final String NOT_EDITABLE = "Đề xuất đang chờ duyệt hoặc đã có kết quả, không thể sửa";
    public static final String NOT_SUBMITTABLE = "Đề xuất đã được gửi hoặc đã có kết quả";
    public static final String NOT_DELETABLE = "Chỉ xóa được bản nháp chưa gửi";
    public static final String NOT_CLAIMABLE = "Đề xuất không còn chờ nhận duyệt (đã có người nhận hoặc đã có kết quả)";
    public static final String NOT_UNDER_REVIEW = "Đề xuất chưa được nhận duyệt hoặc đã có kết quả";
    // Thiếu mục nào thì ghép tên mục vào sau câu này
    public static final String INCOMPLETE = "Cần điền đủ trước khi gửi: ";

    // Tên 3 giai đoạn điền sẵn cho sự kiện tạo từ đề xuất, giống dòng gợi ý ở PhaseSchedule.tsx
    static final String PHASE_UPCOMING = "Sắp diễn ra";
    static final String PHASE_ONGOING = "Đang diễn ra";
    static final String PHASE_COMPLETED = "Đã kết thúc";

    private final EventProposalRepository proposalRepository;
    private final ProposalReviewRepository reviewRepository;
    private final MemberRepository memberRepository;
    private final DepartmentRepository departmentRepository;
    private final EventRepository eventRepository;
    private final EventStaffRepository eventStaffRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    // ---------- Người đề xuất ----------

    @Override
    @Transactional(readOnly = true)
    public List<ProposalSummaryResponse> getMyProposals(String email) {
        Member me = requireMember(email);
        return proposalRepository.findByProposerIdOrderByUpdatedAtDescIdDesc(me.getId()).stream()
                .map(ProposalSummaryResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public ProposalResponse create(String email, ProposalRequest request) {
        Member me = requireMember(email);
        EventProposal proposal = EventProposal.builder().proposer(me).build();   // status mặc định DRAFT
        applyContent(proposal, request);
        proposalRepository.saveAndFlush(proposal);   // flush: có createdAt/updatedAt để trả về
        return toResponse(proposal, me);
    }

    @Override
    @Transactional(readOnly = true)
    public ProposalResponse get(String email, Long id) {
        Member me = requireMember(email);
        EventProposal proposal = proposalRepository.findWithDetailsById(id)
                .filter(p -> canView(p, me))
                .orElseThrow(() -> new NotFoundException(PROPOSAL_NOT_FOUND));
        return toResponse(proposal, me);
    }

    @Override
    @Transactional
    public ProposalResponse update(String email, Long id, ProposalRequest request) {
        Member me = requireMember(email);
        EventProposal proposal = lockOwn(id, me);
        if (!proposal.getStatus().isEditableByProposer()) {
            throw new ConflictException(NOT_EDITABLE);
        }
        applyContent(proposal, request);
        proposalRepository.flush();   // để updatedAt trong response là giờ mới
        return toResponse(proposal, me);
    }

    @Override
    @Transactional
    public ProposalResponse submit(String email, Long id) {
        Member me = requireMember(email);
        EventProposal proposal = lockOwn(id, me);
        if (!proposal.getStatus().isEditableByProposer()) {
            throw new ConflictException(NOT_SUBMITTABLE);
        }
        ensureReadyToSubmit(proposal);
        boolean resubmitted = proposal.getStatus() == ProposalStatus.REVISION_REQUIRED;
        proposal.setStatus(ProposalStatus.SUBMITTED);
        proposal.setSubmittedAt(clock.instant());
        // Gửi lại thì chờ nhận duyệt từ đầu: người nhận duyệt lần trước có thể không phải người duyệt lần này
        proposal.setReviewer(null);
        List<Long> reviewerIds = memberRepository.findActiveIdsByRole(AccountRole.PRESIDENT).stream()
                .filter(memberId -> !memberId.equals(me.getId()))
                .toList();
        eventPublisher.publishEvent(new ProposalSubmittedEvent(proposal.getId(), proposal.getTitle(),
                me.getFullName(), resubmitted, reviewerIds));
        proposalRepository.flush();
        return toResponse(proposal, me);
    }

    @Override
    @Transactional
    public void delete(String email, Long id) {
        Member me = requireMember(email);
        EventProposal proposal = lockOwn(id, me);
        if (proposal.getStatus() != ProposalStatus.DRAFT) {
            throw new ConflictException(NOT_DELETABLE);
        }
        proposalRepository.delete(proposal);
    }

    // ---------- BCN ----------

    @Override
    @Transactional(readOnly = true)
    public List<ProposalSummaryResponse> getProposals(ProposalFilter filter) {
        return proposalRepository.findByStatusInOrderBySubmittedAtDescIdDesc(filter.statuses()).stream()
                .map(ProposalSummaryResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public ProposalResponse claim(String email, Long id) {
        Member me = requireMember(email);
        EventProposal proposal = lockSubmitted(id);
        if (proposal.getStatus() != ProposalStatus.SUBMITTED) {
            throw new ConflictException(NOT_CLAIMABLE);
        }
        proposal.setStatus(ProposalStatus.UNDER_REVIEW);
        proposal.setReviewer(me);
        proposalRepository.flush();
        return toResponse(proposal, me);
    }

    // Khóa dòng đề xuất -> kiểm tra UNDER_REVIEW -> ghi. Không khóa thì 2 BCN cùng bấm "Duyệt" đều thấy UNDER_REVIEW
    // và cùng tạo sự kiện (test race_twoPresidentsApprove_onlyOneEvent)
    @Override
    @Transactional
    public ProposalResponse decide(String email, Long id, ProposalDecisionRequest request) {
        Member me = requireMember(email);
        EventProposal proposal = lockSubmitted(id);
        if (proposal.getStatus() != ProposalStatus.UNDER_REVIEW) {
            throw new ConflictException(NOT_UNDER_REVIEW);
        }
        Instant now = clock.instant();
        proposal.setStatus(request.decision().toStatus());
        // Ai ra quyết định thì ghi người đó (có thể khác người đã nhận duyệt, vd người nhận vắng mặt)
        proposal.setReviewer(me);
        reviewRepository.save(ProposalReview.builder()
                .proposal(proposal)
                .reviewer(me)
                .decision(request.decision())
                .feedback(request.feedback())
                .createdAt(now)
                .build());
        if (request.decision() == ProposalDecision.APPROVED) {
            proposal.setEvent(createEventFrom(proposal, now));
        }
        eventPublisher.publishEvent(new ProposalDecidedEvent(proposal.getId(), proposal.getTitle(),
                proposal.getProposer().getId(), me.getId(), request.decision(), request.feedback(),
                proposal.getEvent() == null ? null : proposal.getEvent().getId()));
        proposalRepository.flush();
        return toResponse(proposal, me);
    }

    // ---------- helpers ----------

    // Sự kiện DRAFT điền sẵn những gì đề xuất có. Mô tả công khai chỉ lấy mục tiêu: kế hoạch chi tiết (ngân sách,
    // phân công) là tài liệu nội bộ, BCN tự viết lại mô tả trước khi công bố
    private Event createEventFrom(EventProposal proposal, Instant now) {
        Event event = Event.builder()
                .name(proposal.getTitle())
                .description(proposal.getObjective())
                .location(proposal.getExpectedLocation())
                .capacity(proposal.getExpectedParticipants())
                .owner(proposal.getProposer())
                .build();
        // Thời gian dự kiến còn ở tương lai thì lập sẵn lịch tối thiểu (bắt đầu = ONGOING, kết thúc = COMPLETED).
        // Đã qua thì để trống: lịch sai còn tệ hơn không có lịch
        Instant start = proposal.getExpectedStartAt();
        Instant end = proposal.getExpectedEndAt();
        if (start != null && end != null && start.isAfter(now) && end.isAfter(start)) {
            event.replacePhases(List.of(
                    phase(PHASE_UPCOMING, now, PhaseKind.UPCOMING),
                    phase(PHASE_ONGOING, start, PhaseKind.ONGOING),
                    phase(PHASE_COMPLETED, end, PhaseKind.COMPLETED)));
        }
        eventRepository.save(event);
        // Người gửi kế hoạch là người tổ chức (requirements 6, chốt 25/11): có sẵn trong team, chốt sự kiện được +4
        eventStaffRepository.save(EventStaff.builder()
                .event(event)
                .member(proposal.getProposer())
                .role(StaffRole.ORGANIZER)
                .build());
        return event;
    }

    private static EventPhase phase(String name, Instant startsAt, PhaseKind kind) {
        return EventPhase.builder().name(name).startsAt(startsAt).kind(kind).build();
    }

    // Bản nháp được dở dang; gửi đi thì BCN phải có đủ thông tin để duyệt. Báo một lần mọi mục còn thiếu
    private static void ensureReadyToSubmit(EventProposal proposal) {
        List<String> missing = new ArrayList<>();
        if (proposal.getObjective() == null) {
            missing.add("mục tiêu");
        }
        if (proposal.getPlanDescription() == null) {
            missing.add("kế hoạch");
        }
        if (proposal.getExpectedStartAt() == null || proposal.getExpectedEndAt() == null) {
            missing.add("thời gian dự kiến");
        }
        if (proposal.getExpectedLocation() == null) {
            missing.add("địa điểm");
        }
        if (!missing.isEmpty()) {
            throw new BadRequestException(INCOMPLETE + String.join(", ", missing));
        }
    }

    private void applyContent(EventProposal proposal, ProposalRequest request) {
        proposal.setTitle(request.title());
        proposal.setObjective(request.objective());
        proposal.setPlanDescription(request.planDescription());
        proposal.setExpectedStartAt(request.expectedStartAt());
        proposal.setExpectedEndAt(request.expectedEndAt());
        proposal.setExpectedLocation(request.expectedLocation());
        proposal.setExpectedParticipants(request.expectedParticipants());
        proposal.setEstimatedBudget(request.estimatedBudget());
        proposal.setDepartment(findDepartment(request.departmentId()));
        proposal.setPlanDocumentUrl(request.planDocumentUrl());
    }

    // id nằm trong body nên sai id là dữ liệu gửi lên sai -> 400 (giống người phụ trách ở EventServiceImpl)
    private Department findDepartment(Long departmentId) {
        if (departmentId == null) {
            return null;
        }
        return departmentRepository.findById(departmentId)
                .orElseThrow(() -> new BadRequestException(DEPARTMENT_NOT_FOUND));
    }

    // Khóa đề xuất của chính mình. Của người khác -> 404 như không tồn tại
    private EventProposal lockOwn(Long id, Member me) {
        return proposalRepository.findByIdForUpdate(id)
                .filter(p -> p.getProposer().getId().equals(me.getId()))
                .orElseThrow(() -> new NotFoundException(PROPOSAL_NOT_FOUND));
    }

    // BCN không thấy bản nháp của người khác -> 404 như không tồn tại
    private EventProposal lockSubmitted(Long id) {
        return proposalRepository.findByIdForUpdate(id)
                .filter(p -> p.getStatus() != ProposalStatus.DRAFT)
                .orElseThrow(() -> new NotFoundException(PROPOSAL_NOT_FOUND));
    }

    private static boolean canView(EventProposal proposal, Member me) {
        if (proposal.getProposer().getId().equals(me.getId())) {
            return true;
        }
        return me.getAccount().getRole() == AccountRole.PRESIDENT && proposal.getStatus() != ProposalStatus.DRAFT;
    }

    private Member requireMember(String email) {
        return memberRepository.findByAccountEmail(email)
                .orElseThrow(() -> new NotFoundException(MEMBER_NOT_FOUND));
    }

    private ProposalResponse toResponse(EventProposal proposal, Member viewer) {
        return ProposalResponse.from(proposal,
                reviewRepository.findByProposalIdOrderByCreatedAtAscIdAsc(proposal.getId()),
                proposal.getProposer().getId().equals(viewer.getId()));
    }
}
