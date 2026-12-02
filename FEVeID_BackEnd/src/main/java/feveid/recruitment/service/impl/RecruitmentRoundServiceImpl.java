package feveid.recruitment.service.impl;

import feveid.common.exception.BadRequestException;
import feveid.common.exception.ConflictException;
import feveid.common.exception.NotFoundException;
import feveid.department.entity.Department;
import feveid.department.repository.DepartmentRepository;
import feveid.recruitment.dto.PublicRoundResponse;
import feveid.recruitment.dto.RoundOpenRequest;
import feveid.recruitment.dto.RoundRequest;
import feveid.recruitment.dto.RoundResponse;
import feveid.recruitment.entity.RecruitmentRound;
import feveid.recruitment.repository.RecruitmentApplicationRepository;
import feveid.recruitment.repository.RecruitmentApplicationRepository.RoundCountRow;
import feveid.recruitment.repository.RecruitmentRoundRepository;
import feveid.recruitment.service.RecruitmentRoundService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RecruitmentRoundServiceImpl implements RecruitmentRoundService {
    public static final String ROUND_NOT_FOUND = "Không tìm thấy đợt tuyển";
    public static final String DEPARTMENT_NOT_FOUND = "Có ban không tồn tại";
    public static final String ANOTHER_ROUND_OPEN = "Đang có một đợt tuyển khác mở, hãy đóng đợt đó trước";
    public static final String ROUND_ENDED = "Đợt tuyển đã quá giờ đóng đơn, hãy sửa giờ đóng đơn trước khi mở";
    public static final String ROUND_HAS_APPLICATIONS = "Đợt tuyển đã có đơn ứng tuyển, không thể xóa";

    private final RecruitmentRoundRepository roundRepository;
    private final RecruitmentApplicationRepository applicationRepository;
    private final DepartmentRepository departmentRepository;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public List<RoundResponse> getRounds() {
        Map<Long, Long> counts = applicationRepository.countByRound().stream()
                .collect(Collectors.toMap(RoundCountRow::getRoundId, RoundCountRow::getTotal));
        Instant now = clock.instant();
        return roundRepository.findAllByOrderByOpensAtDescIdDesc().stream()
                .map(r -> RoundResponse.from(r, now, counts.getOrDefault(r.getId(), 0L)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public RoundResponse getRound(Long id) {
        RecruitmentRound round = roundRepository.findWithDepartmentsById(id)
                .orElseThrow(() -> new NotFoundException(ROUND_NOT_FOUND));
        return toResponse(round);
    }

    // Tạo xong là đóng: HR kiểm tra lại rồi mới bấm mở
    @Override
    @Transactional
    public RoundResponse create(RoundRequest request) {
        RecruitmentRound round = new RecruitmentRound();
        applyContent(round, request);
        return toResponse(roundRepository.save(round));
    }

    // Sửa được cả khi đang mở (vd lùi giờ đóng đơn). Bỏ một ban khỏi đợt thì các đơn đã nộp vào ban đó vẫn còn
    @Override
    @Transactional
    public RoundResponse update(Long id, RoundRequest request) {
        RecruitmentRound round = roundRepository.findWithDepartmentsById(id)
                .orElseThrow(() -> new NotFoundException(ROUND_NOT_FOUND));
        applyContent(round, request);
        return toResponse(round);
    }

    @Override
    @Transactional
    public RoundResponse changeOpen(Long id, RoundOpenRequest request) {
        RecruitmentRound round = roundRepository.findWithDepartmentsById(id)
                .orElseThrow(() -> new NotFoundException(ROUND_NOT_FOUND));
        boolean open = request.open();
        if (open && !round.isOpen()) {
            if (!clock.instant().isBefore(round.getClosesAt())) {
                throw new ConflictException(ROUND_ENDED);
            }
            if (roundRepository.findFirstByOpenTrue().isPresent()) {
                throw new ConflictException(ANOTHER_ROUND_OPEN);
            }
        }
        round.setOpen(open);
        // 2 HR cùng mở 2 đợt: cả hai cùng qua bước kiểm tra ở trên, người ghi sau vấp unique index V24.
        // flush ngay ở đây để bắt lỗi và trả 409, thay vì lỗi lúc commit thành 500
        try {
            roundRepository.saveAndFlush(round);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException(ANOTHER_ROUND_OPEN);
        }
        return toResponse(round);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        RecruitmentRound round = roundRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(ROUND_NOT_FOUND));
        if (applicationRepository.existsByRoundId(id)) {
            throw new ConflictException(ROUND_HAS_APPLICATIONS);
        }
        roundRepository.delete(round);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PublicRoundResponse> getOpenRound() {
        Instant now = clock.instant();
        return roundRepository.findFirstByOpenTrue().map(r -> PublicRoundResponse.from(r, now));
    }

    private void applyContent(RecruitmentRound round, RoundRequest request) {
        round.setName(request.name());
        round.setDescription(request.description());
        round.setOpensAt(request.opensAt());
        round.setClosesAt(request.closesAt());
        round.getDepartments().clear();
        round.getDepartments().addAll(findDepartments(request.departmentIds()));
    }

    // id nằm trong body nên sai id là dữ liệu gửi lên sai -> 400
    private List<Department> findDepartments(List<Long> ids) {
        Set<Long> unique = new HashSet<>(ids);
        List<Department> departments = departmentRepository.findAllById(unique);
        if (departments.size() != unique.size()) {
            throw new BadRequestException(DEPARTMENT_NOT_FOUND);
        }
        return departments;
    }

    private RoundResponse toResponse(RecruitmentRound round) {
        long count = round.getId() == null ? 0 : applicationRepository.countByRoundId(round.getId());
        return RoundResponse.from(round, clock.instant(), count);
    }
}
