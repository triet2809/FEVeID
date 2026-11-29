package feveid.member;

import feveid.account.enums.AccountRole;
import feveid.account.enums.AccountStatus;
import feveid.common.exception.ConflictException;
import feveid.member.dto.ChangeMemberRoleRequest;
import feveid.member.entity.Member;
import feveid.member.enums.MemberStatus;
import feveid.member.service.MemberService;
import feveid.support.ApiTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Đổi vai trò toàn CLB (PATCH /api/members/{id}/role), vd mỗi năm bầu Ban Chủ nhiệm mới
class MemberRoleTest extends ApiTestSupport {

    @Autowired
    MemberService memberService;

    private Member hr;
    private Member president;
    private Member member;
    private String hrToken;

    @BeforeEach
    void setUp() throws Exception {
        cleanDatabase();
        hr = createMember("hr@feveid.test", AccountRole.HR, "Le Thi HR");
        president = createMember("bcn-cu@feveid.test", AccountRole.PRESIDENT, "Chu Nhiem Cu");
        member = createMember("an@feveid.test", AccountRole.MEMBER, "Nguyen Van An");
        hrToken = tokenOf("hr@feveid.test");
    }

    // ---------- Bầu Ban Chủ nhiệm mới ----------

    @Test
    void promoteToPresident_takesEffectOnNextRequest() throws Exception {
        // Token lấy TRƯỚC khi đổi vai trò: không cần đăng nhập lại vì filter đọc role từ DB mỗi request
        String memberToken = tokenOf("an@feveid.test");

        changeRole(member, "PRESIDENT", hrToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("PRESIDENT"));

        mockMvc.perform(get("/api/members/me").header("Authorization", "Bearer " + memberToken))
                .andExpect(jsonPath("$.role").value("PRESIDENT"));
        postDepartment(memberToken).andExpect(status().isCreated());
    }

    @Test
    void demotePresident_losesAccessOnNextRequest() throws Exception {
        String presidentToken = tokenOf("bcn-cu@feveid.test");

        changeRole(president, "MEMBER", hrToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("MEMBER"));

        postDepartment(presidentToken).andExpect(status().isForbidden());
    }

    @Test
    void sameRole_returns200_andChangesNothing() throws Exception {
        changeRole(president, "PRESIDENT", hrToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("PRESIDENT"));
    }

    // ---------- Luật bảo vệ ----------

    @Test
    void changeOwnRole_returns409() throws Exception {
        changeRole(hr, "MEMBER", hrToken)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Không thể tự đổi vai trò của chính mình"));
        assertThat(roleOf(hr)).isEqualTo(AccountRole.HR);
    }

    @Test
    void demoteAnotherHr_whenTwoHrs_returns200() throws Exception {
        Member otherHr = createMember("hr2@feveid.test", AccountRole.HR, "Tran HR Hai");

        changeRole(otherHr, "MEMBER", hrToken).andExpect(status().isOk());
        assertThat(roleOf(otherHr)).isEqualTo(AccountRole.MEMBER);
    }

    @Test
    void disqualifiedMember_returns409() throws Exception {
        member.setMemberStatus(MemberStatus.DISQUALIFIED);
        memberRepository.save(member);

        changeRole(member, "PRESIDENT", hrToken).andExpect(status().isConflict());
        assertThat(roleOf(member)).isEqualTo(AccountRole.MEMBER);
    }

    @Test
    void unknownRole_returns400() throws Exception {
        changeRole(member, "ADMIN", hrToken).andExpect(status().isBadRequest());
    }

    @Test
    void missingRole_returns400() throws Exception {
        mockMvc.perform(patch("/api/members/{id}/role", member.getId())
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownMember_returns404() throws Exception {
        mockMvc.perform(patch("/api/members/{id}/role", 999999)
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"role": "PRESIDENT"}
                                """))
                .andExpect(status().isNotFound());
    }

    // ---------- Phân quyền ----------

    @Test
    void president_cannotChangeRoles() throws Exception {
        // BCN cũ không tự giữ ghế / tự cấp quyền cho người khác được: chỉ HR đổi vai trò
        changeRole(member, "PRESIDENT", tokenOf("bcn-cu@feveid.test")).andExpect(status().isForbidden());
        assertThat(roleOf(member)).isEqualTo(AccountRole.MEMBER);
    }

    @Test
    void member_cannotPromoteThemselves() throws Exception {
        changeRole(member, "HR", tokenOf("an@feveid.test")).andExpect(status().isForbidden());
        assertThat(roleOf(member)).isEqualTo(AccountRole.MEMBER);
    }

    // ---------- Đồng thời ----------

    @Test
    void twoHrsDemoteEachOtherAtOnce_clubKeepsOneHr() throws Exception {
        Member otherHr = createMember("hr2@feveid.test", AccountRole.HR, "Tran HR Hai");
        ChangeMemberRoleRequest toMember = new ChangeMemberRoleRequest(AccountRole.MEMBER);

        // Bỏ khóa (findActiveByRoleForUpdate) thì test này đỏ: 2 transaction cùng đếm thấy 2 HR (chưa thấy thay đổi
        // của nhau) → cùng gỡ → 0 HR, không còn ai tạo tài khoản / đổi vai trò được nữa
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch startGun = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        try {
            futures.add(pool.submit(() -> {
                startGun.await();
                return memberService.changeRole(otherHr.getId(), toMember, "hr@feveid.test");
            }));
            futures.add(pool.submit(() -> {
                startGun.await();
                return memberService.changeRole(hr.getId(), toMember, "hr2@feveid.test");
            }));
            startGun.countDown();

            int rejected = 0;
            for (Future<?> future : futures) {
                try {
                    future.get(30, TimeUnit.SECONDS);
                } catch (ExecutionException e) {
                    assertThat(e.getCause()).isInstanceOf(ConflictException.class);
                    rejected++;
                }
            }
            assertThat(rejected).isEqualTo(1);
        } finally {
            pool.shutdownNow();
        }

        long activeHrs = accountRepository.findAll().stream()
                .filter(a -> a.getRole() == AccountRole.HR && a.getAccountStatus() == AccountStatus.ACTIVE)
                .count();
        assertThat(activeHrs).isEqualTo(1);
    }

    // ---------- Helpers ----------

    private ResultActions changeRole(Member target, String role, String token) throws Exception {
        return mockMvc.perform(patch("/api/members/{id}/role", target.getId())
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"role": "%s"}
                        """.formatted(role)));
    }

    private ResultActions postDepartment(String token) throws Exception {
        return mockMvc.perform(post("/api/departments")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "Ban Truyền thông"}
                        """));
    }

    private AccountRole roleOf(Member m) {
        return accountRepository.findById(m.getAccount().getId()).orElseThrow().getRole();
    }
}
