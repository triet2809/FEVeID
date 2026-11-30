package feveid.account.service.impl;

import feveid.account.dto.AccountResponse;
import feveid.account.dto.ChangePasswordRequest;
import feveid.account.dto.CreateAccountRequest;
import feveid.account.entity.Account;
import feveid.account.enums.AccountStatus;
import feveid.account.repository.AccountRepository;
import feveid.account.service.AccountService;
import feveid.common.exception.BadRequestException;
import feveid.common.exception.ConflictException;
import feveid.common.exception.NotFoundException;
import feveid.member.entity.Member;
import feveid.member.repository.MemberRepository;
import feveid.member.service.MemberHistory;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;


@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

    private final AccountRepository accountRepository;
    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final MemberHistory memberHistory;


    @Override
    @Transactional
    public AccountResponse createAccount(CreateAccountRequest request, String actorEmail) {
        if (accountRepository.existsByEmail(request.email())) {
            throw new ConflictException("Email đã được sử dụng");
        }
        if (request.studentCode() != null
                && memberRepository.existsByStudentCode(request.studentCode())) {
            throw new ConflictException("Mã số sinh viên đã được sử dụng");
        }
        Account savedAccount = accountRepository.save(Account.builder()
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .accountStatus(AccountStatus.ACTIVE)
                .role(request.role())
                .build());

        Member savedMember = memberRepository.save(Member.builder()
                .account(savedAccount)
                .fullName(request.fullName())
                .studentCode(request.studentCode())
                .build());
        // Mốc đầu tiên của Personal Journey: vai trò + trạng thái ban đầu (CTV), do HR nào tạo
        memberHistory.recordCreated(savedMember, savedAccount.getRole(), savedMember.getMemberStatus(),
                memberRepository.findByAccountEmail(actorEmail).orElse(null));

        return new AccountResponse(
                savedAccount.getId(),
                savedAccount.getEmail(),
                savedAccount.getAccountStatus(),
                savedAccount.getRole()
        );
    }


    @Override
    public AccountResponse getAccountById(Long id) {

        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản"));

        return new AccountResponse(
                account.getId(),
                account.getEmail(),
                account.getAccountStatus(),
                account.getRole()
        );
    }

    @Override
    public List<AccountResponse> getAllAccounts() {
        return accountRepository.findAll()
                .stream()
                .map(account -> new AccountResponse(
                        account.getId(),
                        account.getEmail(),
                        account.getAccountStatus(),
                        account.getRole()
                ))
                .toList();
    }

    @Override
    @Transactional
    public void changePassword(String email, ChangePasswordRequest request) {
        // 1. Email lấy từ JWT nên gần như chắc chắn tồn tại; vẫn kiểm tra phòng khi tài khoản bị xóa sau lúc đăng nhập
        Account account = accountRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy tài khoản"));

        // 2. BCrypt mỗi lần encode trộn một "muối" (salt) ngẫu nhiên → cùng mật khẩu cho ra hash khác nhau.
        //    matches() lấy salt nằm sẵn trong hash cũ để băm lại mật khẩu vừa gõ rồi mới so sánh.
        if (!passwordEncoder.matches(request.currentPassword(), account.getPasswordHash())) {
            // 400 chứ không phải 401: frontend coi 401 là hết phiên và đá về /login
            throw new BadRequestException("Mật khẩu hiện tại không đúng");
        }

        // 3. Không so sánh newPassword.equals(currentPassword): so với hash trong DB mới chắc chắn
        //    "mật khẩu mới khác mật khẩu đang dùng thật"
        if (passwordEncoder.matches(request.newPassword(), account.getPasswordHash())) {
            throw new BadRequestException("Mật khẩu mới phải khác mật khẩu hiện tại");
        }

        // 4. Chỉ lưu hash, không bao giờ lưu mật khẩu gõ chữ.
        //    account là entity đang được quản lý trong @Transactional → Hibernate tự UPDATE khi commit (dirty checking),
        //    không cần gọi save()
        account.setPasswordHash(passwordEncoder.encode(request.newPassword()));
    }
}
