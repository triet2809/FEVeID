package feveid.recruitment.service.impl;

import feveid.account.enums.AccountRole;
import feveid.common.config.TimeConfig;
import feveid.common.csv.Csv;
import feveid.common.exception.BadRequestException;
import feveid.common.exception.ConflictException;
import feveid.common.exception.ForbiddenException;
import feveid.common.exception.NotFoundException;
import feveid.department.entity.Department;
import feveid.department.repository.DepartmentMembershipRepository;
import feveid.member.entity.Member;
import feveid.member.repository.MemberRepository;
import feveid.recruitment.dto.ApplicationRequest;
import feveid.recruitment.dto.ApplicationResponse;
import feveid.recruitment.dto.ApplicationStatusRequest;
import feveid.recruitment.dto.ApplicationSubmittedResponse;
import feveid.recruitment.dto.ApplicationSummaryResponse;
import feveid.recruitment.entity.RecruitmentApplication;
import feveid.recruitment.entity.RecruitmentRound;
import feveid.recruitment.enums.ApplicationStatus;
import feveid.recruitment.events.ApplicationSubmittedEvent;
import feveid.recruitment.repository.RecruitmentApplicationRepository;
import feveid.recruitment.repository.RecruitmentRoundRepository;
import feveid.recruitment.service.RecruitmentApplicationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecruitmentApplicationServiceImpl implements RecruitmentApplicationService {
    public static final String ROUND_NOT_FOUND = RecruitmentRoundServiceImpl.ROUND_NOT_FOUND;
    public static final String ROUND_NOT_ACCEPTING = "Đợt tuyển này hiện không nhận đơn";
    public static final String DEPARTMENT_NOT_RECRUITING = "Ban này không tuyển trong đợt này";
    public static final String EMAIL_ALREADY_APPLIED = "Email này đã nộp đơn trong đợt tuyển này";
    public static final String APPLICATION_NOT_FOUND = "Không tìm thấy đơn ứng tuyển";
    public static final String MEMBER_NOT_FOUND = "Không tìm thấy hồ sơ thành viên";
    public static final String NOT_ALLOWED = "Bạn không có quyền xem đơn ứng tuyển";
    public static final String OTHER_DEPARTMENT = "Bạn chỉ xem được đơn ứng tuyển vào ban mình";
    public static final String INVALID_TRANSITION =
            "Không thể chuyển trạng thái này (chỉ đi tiếp các vòng, đơn đã có kết quả thì không đổi được)";

    public static final String CSV_HEADER = "Họ tên,Email,Số điện thoại,MSSV,Trường,Ngành,Khóa,Ban,Trạng thái,"
            + "Link CV,Giới thiệu,Ghi chú,Thời điểm nộp";
    private static final DateTimeFormatter CSV_TIME =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(TimeConfig.CLUB_ZONE);

    private final RecruitmentApplicationRepository applicationRepository;
    private final RecruitmentRoundRepository roundRepository;
    private final MemberRepository memberRepository;
    private final DepartmentMembershipRepository membershipRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    // ---------- Khách nộp đơn ----------

    @Override
    @Transactional
    public ApplicationSubmittedResponse submit(ApplicationRequest request) {
        // Khóa dòng đợt tuyển: 2 đơn cùng email gửi cùng lúc thì đơn sau đợi, rồi thấy email đã có -> 409
        RecruitmentRound round = roundRepository.findByIdForUpdate(request.roundId())
                .orElseThrow(() -> new NotFoundException(ROUND_NOT_FOUND));
        if (!round.isAccepting(clock.instant())) {
            throw new ConflictException(ROUND_NOT_ACCEPTING);
        }
        Department department = round.getDepartments().stream()
                .filter(d -> d.getId().equals(request.departmentId()))
                .findFirst()
                .orElseThrow(() -> new BadRequestException(DEPARTMENT_NOT_RECRUITING));
        if (applicationRepository.existsByRoundIdAndEmailIgnoreCase(round.getId(), request.email())) {
            throw new ConflictException(EMAIL_ALREADY_APPLIED);
        }
        ApplicationSubmittedResponse response =
                new ApplicationSubmittedResponse(round.getName(), department.getName(), request.email());
        // Bot điền ô bẫy: trả lời y như thành công để bot không biết mà đổi cách, nhưng không lưu, không gửi email.
        // Kiểm tra SAU các bước trên để bot cũng nhận đúng các lỗi 400/409 như người thật
        if (request.isLikelyBot()) {
            log.info("Bỏ qua đơn ứng tuyển điền ô bẫy (email {})", request.email());
            return response;
        }
        RecruitmentApplication application = applicationRepository.save(RecruitmentApplication.builder()
                .round(round)
                .department(department)
                .fullName(request.fullName())
                .email(request.email())
                .phone(request.phone())
                .studentCode(request.studentCode())
                .school(request.school())
                .major(request.major())
                .cohort(request.cohort())
                .introduction(request.introduction())
                .cvUrl(request.cvUrl())
                .build());
        eventPublisher.publishEvent(new ApplicationSubmittedEvent(application.getId()));
        return response;
    }

    // ---------- HR/BCN, Trưởng/Phó ban ----------

    @Override
    @Transactional(readOnly = true)
    public List<ApplicationSummaryResponse> getApplications(String viewerEmail, Long roundId, Long departmentId,
                                                            ApplicationStatus status) {
        return findApplications(viewerEmail, roundId, departmentId, status).stream()
                .map(ApplicationSummaryResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ApplicationResponse getApplication(String viewerEmail, Long id) {
        Scope scope = scopeOf(viewerEmail);
        RecruitmentApplication application = applicationRepository.findWithDetailsById(id)
                // Đơn của ban khác -> 404 như không tồn tại (giống đề xuất của người khác ở Bài 19)
                .filter(a -> scope.covers(a.getDepartment().getId()))
                .orElseThrow(() -> new NotFoundException(APPLICATION_NOT_FOUND));
        return ApplicationResponse.from(application, scope.all());
    }

    // Chỉ HR/BCN (controller chặn). Khóa dòng rồi mới kiểm tra bước chuyển: 2 người cùng bấm thì người sau đọc
    // được trạng thái mới nhất, không có chuyện PASSED bị ghi đè thành REJECTED
    @Override
    @Transactional
    public ApplicationResponse changeStatus(Long id, ApplicationStatusRequest request) {
        RecruitmentApplication application = applicationRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException(APPLICATION_NOT_FOUND));
        // Giữ nguyên trạng thái = chỉ sửa ghi chú, đơn đã có kết quả vẫn sửa ghi chú được
        if (request.status() != application.getStatus() && !application.getStatus().canMoveTo(request.status())) {
            throw new ConflictException(INVALID_TRANSITION);
        }
        application.setStatus(request.status());
        application.setNote(request.note());
        applicationRepository.flush();  // để updatedAt trong response là giờ vừa sửa
        return ApplicationResponse.from(application, true);
    }

    @Override
    @Transactional(readOnly = true)
    public CsvExport export(String viewerEmail, Long roundId, Long departmentId, ApplicationStatus status) {
        StringBuilder csv = Csv.start(CSV_HEADER);
        for (RecruitmentApplication a : findApplications(viewerEmail, roundId, departmentId, status)) {
            Csv.appendRow(csv,
                    a.getFullName(),
                    a.getEmail(),
                    a.getPhone(),
                    a.getStudentCode(),
                    a.getSchool(),
                    a.getMajor(),
                    a.getCohort(),
                    a.getDepartment().getName(),
                    statusLabel(a.getStatus()),
                    a.getCvUrl(),
                    a.getIntroduction(),
                    a.getNote(),
                    CSV_TIME.format(a.getCreatedAt()));
        }
        return new CsvExport("ung-vien-dot-" + roundId + ".csv", Csv.toBytes(csv));
    }

    private List<RecruitmentApplication> findApplications(String viewerEmail, Long roundId, Long departmentId,
                                                          ApplicationStatus status) {
        Scope scope = scopeOf(viewerEmail);
        if (departmentId != null && !scope.covers(departmentId)) {
            throw new ForbiddenException(OTHER_DEPARTMENT);
        }
        if (!roundRepository.existsById(roundId)) {
            throw new NotFoundException(ROUND_NOT_FOUND);
        }
        // Trưởng/Phó ban không chọn ban thì mặc định là ban mình
        Long effectiveDepartmentId = departmentId != null ? departmentId : scope.departmentId();
        return applicationRepository.findByRoundIdOrderByCreatedAtDescIdDesc(roundId).stream()
                .filter(a -> effectiveDepartmentId == null || a.getDepartment().getId().equals(effectiveDepartmentId))
                .filter(a -> status == null || a.getStatus() == status)
                .toList();
    }

    // HR/BCN thấy mọi ban (departmentId = null). Trưởng/Phó ban chỉ ban mình (chốt 03/12, chỉ xem)
    private record Scope(Long departmentId) {
        static final Scope ALL = new Scope(null);

        boolean all() {
            return departmentId == null;
        }

        boolean covers(Long id) {
            return all() || departmentId.equals(id);
        }
    }

    private Scope scopeOf(String viewerEmail) {
        Member viewer = memberRepository.findByAccountEmail(viewerEmail)
                .orElseThrow(() -> new NotFoundException(MEMBER_NOT_FOUND));
        AccountRole role = viewer.getAccount().getRole();
        if (role == AccountRole.HR || role == AccountRole.PRESIDENT) {
            return Scope.ALL;
        }
        return membershipRepository.findByMemberIdAndEndDateIsNull(viewer.getId())
                .filter(m -> m.getPosition().isManager())
                .map(m -> new Scope(m.getDepartment().getId()))
                .orElseThrow(() -> new ForbiddenException(NOT_ALLOWED));
    }

    private static String statusLabel(ApplicationStatus status) {
        return switch (status) {
            case APPLIED -> "Đã nộp";
            case SCREENING -> "Sàng lọc";
            case INTERVIEW -> "Phỏng vấn";
            case PASSED -> "Đạt";
            case REJECTED -> "Không đạt";
        };
    }
}
