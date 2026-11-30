package feveid.common.config;

import feveid.TestcontainersConfiguration;
import feveid.account.entity.Account;
import feveid.account.enums.AccountRole;
import feveid.account.repository.AccountRepository;
import feveid.member.repository.MemberRepository;
import feveid.member.service.MemberHistory;
import feveid.support.DatabaseCleaner;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class BootstrapHrAccountTest {

    private static final String EMAIL = "hr@feveid.vn";
    private static final String PASSWORD = "MatKhauRatDai123";

    @Autowired
    JdbcTemplate jdbcTemplate;
    @Autowired
    AccountRepository accountRepository;
    @Autowired
    MemberRepository memberRepository;
    @Autowired
    PasswordEncoder passwordEncoder;
    @Autowired
    MemberHistory memberHistory;

    @BeforeEach
    void cleanDatabase() {
        DatabaseCleaner.clean(jdbcTemplate);
    }

    // Tạo runner bằng tay để tự chọn email/mật khẩu cho từng test
    private BootstrapHrAccount runner(String email, String password) {
        return new BootstrapHrAccount(accountRepository, memberRepository, passwordEncoder, memberHistory, email, password);
    }

    @Test
    void createsHrAccountWhenDatabaseIsEmpty() {
        runner(EMAIL, PASSWORD).run(null);

        Account hr = accountRepository.findAll().getFirst();
        assertThat(accountRepository.count()).isEqualTo(1);
        assertThat(hr.getEmail()).isEqualTo(EMAIL);
        assertThat(hr.getRole()).isEqualTo(AccountRole.HR);
        assertThat(passwordEncoder.matches(PASSWORD, hr.getPasswordHash())).isTrue();
        assertThat(memberRepository.count()).isEqualTo(1);
        // Mốc đầu của Personal Journey (Bài 16.1): vai trò HR + trạng thái CTV, người tạo = hệ thống (null)
        assertThat(jdbcTemplate.queryForList(
                "SELECT type || ':' || to_value FROM member_changes WHERE from_value IS NULL AND changed_by_member_id IS NULL",
                String.class)).containsExactlyInAnyOrder("ROLE:HR", "STATUS:CTV");
    }

    @Test
    void doesNothingWhenAnyAccountExists() {
        runner(EMAIL, PASSWORD).run(null);
        runner("other@feveid.vn", PASSWORD).run(null);

        assertThat(accountRepository.count()).isEqualTo(1);
        assertThat(accountRepository.existsByEmail("other@feveid.vn")).isFalse();
    }

    @Test
    void doesNothingWhenEmailNotSet() {
        runner("", "").run(null);

        assertThat(accountRepository.count()).isZero();
    }

    @Test
    void rejectsShortPassword() {
        assertThatThrownBy(() -> runner(EMAIL, "ngan").run(null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(accountRepository.count()).isZero();
    }
}