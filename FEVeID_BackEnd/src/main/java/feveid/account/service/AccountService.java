package feveid.account.service;

import feveid.account.dto.AccountResponse;
import feveid.account.dto.ChangePasswordRequest;
import feveid.account.dto.CreateAccountRequest;

import java.util.List;

public interface AccountService {
    // actorEmail = HR đang tạo (ghi vào lịch sử Personal Journey)
    AccountResponse createAccount(CreateAccountRequest request, String actorEmail);


    AccountResponse getAccountById(Long id);

    List<AccountResponse> getAllAccounts();

    void changePassword(String email, ChangePasswordRequest request);

}
