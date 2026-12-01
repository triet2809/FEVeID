package feveid.member.service.impl;

import feveid.account.entity.Account;
import feveid.account.enums.AccountRole;
import feveid.account.enums.AccountStatus;
import feveid.account.repository.AccountRepository;
import feveid.common.exception.ConflictException;
import feveid.common.exception.NotFoundException;
import feveid.department.repository.DepartmentMembershipRepository;
import feveid.member.dto.ChangeMemberRoleRequest;
import feveid.member.dto.ChangeMemberStatusRequest;
import feveid.member.dto.MemberResponse;
import feveid.member.dto.UpdateMyProfileRequest;
import feveid.member.entity.Member;
import feveid.member.events.MemberRoleChangedEvent;
import feveid.member.events.MemberStatusChangedEvent;
import feveid.member.enums.MemberStatus;
import feveid.member.repository.MemberRepository;
import feveid.member.service.MemberHistory;
import feveid.member.service.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MemberServiceImpl implements MemberService {
    private final MemberRepository memberRepository;
    private final DepartmentMembershipRepository membershipRepository;
    private final AccountRepository accountRepository;
    private final MemberHistory memberHistory;
    private final ApplicationEventPublisher eventPublisher;


    @Override
    @Transactional(readOnly = true)
    public MemberResponse getMyProfile(String email) {
        return MemberResponse.from(findByEmail(email));
    }


    @Override
    @Transactional
    public MemberResponse updateMyProfile(String email, UpdateMyProfileRequest request) {
        Member member = findByEmail(email);

        //PATCH: null = không gửi = giữ nguyên giá trị cũ
        if (request.phone() != null) {
            member.setPhone(request.phone());
        }
        if (request.avatarUrl() != null) {
            member.setAvatarUrl(request.avatarUrl());
        }
        //Không cần gọi save(): member đang được quản lý trong transaction
        // Hibernate tự UPDATE khi commit (dirty checking)

        return MemberResponse.from(member);
    }


    private Member findByEmail(String email) {
        return memberRepository.findByAccountEmail(email).orElseThrow(() -> new NotFoundException("Không tìm thấy hồ sơ thành viên"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<MemberResponse> getMembers(MemberStatus status){
        List<Member> members = (status == null)
                ? memberRepository.findAllByOrderByFullNameAsc()
                : memberRepository.findByMemberStatusOrderByFullName(status);
        return members.stream().map(MemberResponse::from).toList();
    }
    @Override
    @Transactional(readOnly = true)
    public MemberResponse getMemberById(Long id){
        return MemberResponse.from(findById(id));
    }

    @Override
    @Transactional
    public MemberResponse changeStatus (Long id, ChangeMemberStatusRequest request, String actorEmail){
    Member member = findById(id);
    MemberStatus current = member.getMemberStatus();
    MemberStatus target = request.status();

    if(!current.canTransitionTo(target)){
        throw new ConflictException("Không thể chuyển trạng thái từ %s sang %s".formatted(current,target));
    }
    member.setMemberStatus(target);
    // Ô member_status bị ghi đè → ghi thêm 1 dòng lịch sử để Personal Journey còn biết trạng thái cũ
    Member actor = findByEmail(actorEmail);
    memberHistory.recordStatus(member, current, target, actor);
    // Disqualify = rời CLB -> Khóa đăng nhập luôn (login chặn DISABLE)
        if (target == MemberStatus.DISQUALIFIED){
            member.getAccount().setAccountStatus(AccountStatus.DISABLED);
            //...và rút khỏi ban đang ở (đóng dòng, không xóa: giữ lịch sử cho personal journey)
            membershipRepository.findByMemberIdAndEndDateIsNull(id)
                    .ifPresent(m -> m.setEndDate(LocalDate.now()));
        }
        //Không cần save(): member và account đều đang được quản lý trong transaction (dirty checking)
        // Phát sự kiện ở cuối, sau khi luật chuyển trạng thái đã qua (sai luật thì đã ném 409 ở trên)
        eventPublisher.publishEvent(new MemberStatusChangedEvent(id, current, target, actor.getId()));
        return MemberResponse.from(member);
    }

    @Override
    @Transactional
    public MemberResponse changeRole(Long id, ChangeMemberRoleRequest request, String actorEmail) {
        Member member = findById(id);
        Account account = member.getAccount();
        AccountRole target = request.role();

        // Tự gỡ quyền HR của mình thì không ai trả lại được → đổi vai trò luôn do một HR KHÁC làm
        if (account.getEmail().equals(actorEmail)) {
            throw new ConflictException("Không thể tự đổi vai trò của chính mình");
        }
        if (member.getMemberStatus() == MemberStatus.DISQUALIFIED) {
            throw new ConflictException("Thành viên đã bị loại, không đổi vai trò được");
        }
        if (account.getRole() == target) {
            return MemberResponse.from(member); // đã đúng vai trò → không làm gì
        }
        if (account.getRole() == AccountRole.HR) {
            // Khóa mọi dòng HR rồi mới đếm. HR A gỡ quyền B đúng lúc B gỡ quyền A: transaction đến sau phải chờ,
            // rồi thấy người kia đã không còn là HR → còn 1 HR → bị từ chối. Không khóa thì cả hai cùng đếm thấy 2 → mất hết HR
            List<Account> activeHrs = accountRepository.findActiveByRoleForUpdate(AccountRole.HR);
            if (activeHrs.size() <= 1) {
                throw new ConflictException("CLB phải còn ít nhất một HR");
            }
        }
        // Có hiệu lực ngay ở request kế tiếp: JwtAuthenticationFilter đọc lại role từ DB mỗi request
        AccountRole previous = account.getRole();
        account.setRole(target);
        memberHistory.recordRole(member, previous, target, findByEmail(actorEmail));
        eventPublisher.publishEvent(new MemberRoleChangedEvent(id, previous, target));
        return MemberResponse.from(member);
    }

    private Member findById(Long id) {
        return memberRepository.findById(id).orElseThrow(() -> new NotFoundException("Không tìm thấy thành viên"));
    }
}