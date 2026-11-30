package feveid.account.controller;


import feveid.account.dto.AccountResponse;
import feveid.account.dto.ChangePasswordRequest;
import feveid.account.dto.CreateAccountRequest;
import feveid.account.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/accounts")
@Tag(name = "Account Management", description = "Các API quản lý tài khoản thành viên trong FEVeID")
public class AccountController {

    private final AccountService accountService;

    // Phần này tự gen ra bằng cách click chuột vào ô bóng đèn
    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping("/register")
    @PreAuthorize("hasRole('HR')")
    @Operation(summary = "Đăng ký tài khoản mới", description = "Tạo một tài khoản mới theo role mặc định là MEMBER")
    public ResponseEntity<AccountResponse> createAccount(@Valid @RequestBody CreateAccountRequest request,
                                                         Authentication authentication) {
        AccountResponse response = accountService.createAccount(request, authentication.getName());
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('HR','PRESIDENT') or @accountAccess.isSelf(#id,authentication.name)")
    @Operation(summary = "Lấy thông tin tài khoản", description = "Tìm kiếm tài khoản theo ID")
    public ResponseEntity<AccountResponse> getAccountById(@PathVariable Long id) {
        AccountResponse response = accountService.getAccountById(id);
        return ResponseEntity.ok(response);
    }
    @GetMapping
    @PreAuthorize("hasAnyRole('HR','PRESIDENT')")
    @Operation(summary = "Lấy danh sách tất cả tài khoản", description = "Sử dụng cho HR/Admin/President để lấy danh sách toàn bộ tài khoản")
    public ResponseEntity<List<AccountResponse>> getAllAccounts() {
        List <AccountResponse> response = accountService.getAllAccounts();
        return ResponseEntity.ok(response);
    }
    @PutMapping("/me/password")
    @Operation(summary = "Đổi mật khẩu của chính mình",
            description = "Thành công → 204. Sai mật khẩu hiện tại → 400 (không phải 401, để frontend không đá về trang đăng nhập)")
    public ResponseEntity<Void> changeMyPassword(@Valid @RequestBody ChangePasswordRequest request,
                                                 Authentication authentication) {
        // authentication.getName() = email lấy từ JWT; không nhận email/id từ body để không ai đổi được mật khẩu người khác
        accountService.changePassword(authentication.getName(), request);
        return ResponseEntity.noContent().build();
    }
}
