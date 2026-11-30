package feveid.member;

import com.jayway.jsonpath.JsonPath;
import feveid.account.enums.AccountRole;
import feveid.member.entity.Member;
import feveid.member.entity.MemberChange;
import feveid.member.enums.MemberChangeType;
import feveid.member.repository.MemberChangeRepository;
import feveid.support.ApiTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Lịch sử vai trò / trạng thái cho Personal Journey (requirements.md 2.3, Bài 16.1)
class MemberChangeTest extends ApiTestSupport {

    @Autowired
    private MemberChangeRepository memberChangeRepository;

    private Member hr;
    private Member an;
    private String hrToken;

    @BeforeEach
    void setUp() throws Exception {
        cleanDatabase();
        // createMember ghi thẳng repository (không qua service) nên chưa có dòng lịch sử nào
        hr = createMember("hr@feveid.test", AccountRole.HR, "Le Thi HR");
        createMember("hr2@feveid.test", AccountRole.HR, "Tran HR Hai");
        an = createMember("an@feveid.test", AccountRole.MEMBER, "Nguyen Van An");
        hrToken = tokenOf("hr@feveid.test");
    }

    // ---------- Tạo tài khoản ----------

    @Test
    void createAccount_recordsInitialRoleAndStatus_byWhichHr() throws Exception {
        String body = asHr(post("/api/accounts/register"), """
                {"email": "binh@feveid.test", "password": "Secret123", "fullName": "Tran Binh", "role": "PRESIDENT"}
                """)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String email = JsonPath.read(body, "$.email");
        Member binh = memberRepository.findByAccountEmail(email).orElseThrow();

        assertThat(history(binh))
                .extracting(MemberChange::getType, MemberChange::getFromValue, MemberChange::getToValue)
                .containsExactlyInAnyOrder(
                        tuple(MemberChangeType.ROLE, null, "PRESIDENT"),
                        tuple(MemberChangeType.STATUS, null, "CTV"));
        assertThat(history(binh)).allSatisfy(c -> assertThat(c.getChangedBy().getId()).isEqualTo(hr.getId()));
    }

    // ---------- Đổi trạng thái ----------

    @Test
    void changeStatus_recordsFromTo_andWho() throws Exception {
        changeStatus(an, "ACTIVE").andExpect(status().isOk());
        changeStatus(an, "INACTIVE").andExpect(status().isOk());

        assertThat(history(an))
                .extracting(MemberChange::getType, MemberChange::getFromValue, MemberChange::getToValue)
                .containsExactly(  // đúng thứ tự thời gian
                        tuple(MemberChangeType.STATUS, "CTV", "ACTIVE"),
                        tuple(MemberChangeType.STATUS, "ACTIVE", "INACTIVE"));
        assertThat(history(an).getFirst().getChangedBy().getId()).isEqualTo(hr.getId());
        assertThat(history(an).getFirst().getChangedAt()).isNotNull();
    }

    @Test
    void changeStatus_rejected_recordsNothing() throws Exception {
        changeStatus(an, "INACTIVE").andExpect(status().isConflict());  // CTV không sang thẳng INACTIVE được

        assertThat(history(an)).isEmpty();
    }

    // ---------- Đổi vai trò ----------

    @Test
    void changeRole_recordsFromTo() throws Exception {
        changeRole(an, "PRESIDENT").andExpect(status().isOk());
        changeRole(an, "MEMBER").andExpect(status().isOk());

        assertThat(history(an))
                .extracting(MemberChange::getType, MemberChange::getFromValue, MemberChange::getToValue)
                .containsExactly(
                        tuple(MemberChangeType.ROLE, "MEMBER", "PRESIDENT"),
                        tuple(MemberChangeType.ROLE, "PRESIDENT", "MEMBER"));
    }

    @Test
    void changeRole_sameRoleOrRejected_recordsNothing() throws Exception {
        changeRole(an, "MEMBER").andExpect(status().isOk());      // đã là MEMBER: không đổi gì
        changeRole(hr, "MEMBER").andExpect(status().isConflict()); // tự đổi vai trò của mình

        assertThat(history(an)).isEmpty();
        assertThat(history(hr)).isEmpty();
    }

    // ---------- Chỉ thêm, không sửa/xóa (trigger V17) ----------

    @Test
    void database_rejectsUpdateAndDelete() throws Exception {
        changeStatus(an, "ACTIVE").andExpect(status().isOk());

        assertThatThrownBy(() -> jdbcTemplate.update("UPDATE member_changes SET to_value = 'DISQUALIFIED'"))
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> jdbcTemplate.update("DELETE FROM member_changes"))
                .isInstanceOf(DataAccessException.class);
        assertThat(history(an)).hasSize(1);
    }

    // ---------- Hỗ trợ ----------

    private List<MemberChange> history(Member member) {
        return memberChangeRepository.findByMemberIdOrderByChangedAtAscIdAsc(member.getId());
    }

    private ResultActions changeStatus(Member member, String status) throws Exception {
        return asHr(patch("/api/members/{id}/status", member.getId()), "{\"status\": \"%s\"}".formatted(status));
    }

    private ResultActions changeRole(Member member, String role) throws Exception {
        return asHr(patch("/api/members/{id}/role", member.getId()), "{\"role\": \"%s\"}".formatted(role));
    }

    private ResultActions asHr(MockHttpServletRequestBuilder request,
                               String json) throws Exception {
        return mockMvc.perform(request.header("Authorization", "Bearer " + hrToken)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
