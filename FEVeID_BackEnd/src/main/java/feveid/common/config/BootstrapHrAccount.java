package feveid.common.config;

import feveid.account.entity.Account;
import feveid.account.enums.AccountRole;
import feveid.account.repository.AccountRepository;
import feveid.member.entity.Member;
import feveid.member.repository.MemberRepository;
import feveid.member.service.MemberHistory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// Tạo tài khoản HR đầu tiên trên production (không có profile dev nên DevDataSeeder không chạy).
// Chỉ làm khi: có đặt BOOTSTRAP_HR_EMAIL và DB chưa có tài khoản nào → chạy lại bao nhiêu lần cũng không tạo thêm.
@Slf4j
@Component
public class BootstrapHrAccount implements ApplicationRunner {

    private final AccountRepository accountRepository;
    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final MemberHistory memberHistory;
    private final String email;
    private final String password;

    public BootstrapHrAccount(AccountRepository accountRepository,
                              MemberRepository memberRepository,
                              PasswordEncoder passwordEncoder,
                              MemberHistory memberHistory,
                              @Value("${BOOTSTRAP_HR_EMAIL:}") String email,       // ":" = mặc định chuỗi rỗng nếu không đặt
                              @Value("${BOOTSTRAP_HR_PASSWORD:}") String password) {
        this.accountRepository = accountRepository;
        this.memberRepository = memberRepository;
        this.passwordEncoder = passwordEncoder;
        this.memberHistory = memberHistory;
        this.email = email;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        // 1. Không đặt BOOTSTRAP_HR_EMAIL → không làm gì (dev, test, production sau lần đầu)
        if (email.isBlank()) {
            return;
        }
        // 2. DB đã có tài khoản → không bao giờ tạo thêm hay ghi đè
        if (accountRepository.count() > 0) {
            log.info("Bootstrap HR: DB đã có tài khoản, bỏ qua (có thể xóa BOOTSTRAP_HR_* khỏi .env)");
            return;
        }
        // 3. Chỉ kiểm tra mật khẩu khi thật sự sắp tạo tài khoản
        if (password.length() < 12) {
            throw new IllegalStateException("BOOTSTRAP_HR_PASSWORD phải dài ít nhất 12 ký tự");
        }

        Account hr = accountRepository.save(Account.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(password))
                .role(AccountRole.HR)
                .build());
        Member member = memberRepository.save(Member.builder()
                .account(hr)
                .fullName("HR")
                .build());
        // Mốc đầu của Personal Journey; actor null = hệ thống tạo
        memberHistory.recordCreated(member, AccountRole.HR, member.getMemberStatus(), null);
        log.info("Bootstrap HR: đã tạo tài khoản {}", email);
    }
}