package feveid.account.repository;

import feveid.account.entity.Account;
import feveid.account.enums.AccountRole;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByEmail(String email);
    boolean existsByEmail(String email);

    // SELECT ... FOR UPDATE các tài khoản còn đăng nhập được có role này: transaction khác muốn khóa cùng các dòng
    // phải chờ transaction này xong. Dùng khi gỡ quyền HR để 2 HR gỡ quyền nhau cùng lúc không làm CLB mất hết HR
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.role = :role and a.accountStatus = feveid.account.enums.AccountStatus.ACTIVE")
    List<Account> findActiveByRoleForUpdate(@Param("role") AccountRole role);
}
