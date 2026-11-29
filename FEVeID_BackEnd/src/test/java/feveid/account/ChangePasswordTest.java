package feveid.account;

import feveid.account.enums.AccountRole;
import feveid.auth.security.AuthCookies;
import feveid.support.ApiTestSupport;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ChangePasswordTest extends ApiTestSupport {
    private static final String EMAIL = "member@feveid.test";
    private static final String NEW_PASSWORD = "NewSecret456";

    @BeforeEach
    void setUp() {
        cleanDatabase();
        createMember(EMAIL, AccountRole.MEMBER, "Thành viên");
    }

    private ResultActions changePassword(String token, String current, String next) throws Exception {
        return mockMvc.perform(put("/api/accounts/me/password")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(current, next)));
    }

    private ResultActions login(String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "password": "%s"}
                        """.formatted(EMAIL, password)));
    }

    private static String body(String current, String next) {
        return """
                {"currentPassword": "%s", "newPassword": "%s"}
                """.formatted(current, next);
    }

    @Test
    void correctCurrentPassword_changesPassword() throws Exception {
        changePassword(tokenOf(EMAIL), PASSWORD, NEW_PASSWORD)
                .andExpect(status().isNoContent());

        login(NEW_PASSWORD).andExpect(status().isNoContent());
        login(PASSWORD).andExpect(status().isUnauthorized());
    }

    @Test
    void wrongCurrentPassword_returns400_andKeepsOldPassword() throws Exception {
        // 400 chứ không phải 401: frontend coi 401 là "hết phiên" và đá về /login
        changePassword(tokenOf(EMAIL), "WrongPass999", NEW_PASSWORD)
                .andExpect(status().isBadRequest());

        login(PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void newPasswordSameAsCurrent_returns400() throws Exception {
        changePassword(tokenOf(EMAIL), PASSWORD, PASSWORD)
                .andExpect(status().isBadRequest());
    }

    @Test
    void newPasswordTooShort_returns400() throws Exception {
        changePassword(tokenOf(EMAIL), PASSWORD, "Short1")
                .andExpect(status().isBadRequest());

        login(PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void notSignedIn_returns401() throws Exception {
        mockMvc.perform(put("/api/accounts/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(PASSWORD, NEW_PASSWORD)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void cookieWithoutCsrfHeader_returns403_andKeepsOldPassword() throws Exception {
        // Trang web lạ lừa trình duyệt gửi kèm cookie đăng nhập nhưng không đọc được XSRF-TOKEN để gắn header
        Cookie accessToken = login(PASSWORD).andReturn().getResponse().getCookie(AuthCookies.ACCESS_TOKEN);

        mockMvc.perform(put("/api/accounts/me/password")
                        .cookie(accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(PASSWORD, NEW_PASSWORD)))
                .andExpect(status().isForbidden());

        login(PASSWORD).andExpect(status().isNoContent());
    }
}