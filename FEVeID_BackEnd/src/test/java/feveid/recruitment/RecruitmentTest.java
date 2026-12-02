package feveid.recruitment;

import com.jayway.jsonpath.JsonPath;
import feveid.account.enums.AccountRole;
import feveid.common.config.TimeConfig;
import feveid.common.exception.ConflictException;
import feveid.department.entity.Department;
import feveid.department.entity.DepartmentMembership;
import feveid.department.enums.DepartmentPosition;
import feveid.member.entity.Member;
import feveid.recruitment.dto.ApplicationRequest;
import feveid.recruitment.dto.RoundOpenRequest;
import feveid.recruitment.enums.ApplicationStatus;
import feveid.recruitment.repository.RecruitmentApplicationRepository;
import feveid.recruitment.service.RecruitmentApplicationService;
import feveid.recruitment.service.RecruitmentRoundService;
import feveid.support.ApiTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static feveid.recruitment.service.impl.RecruitmentApplicationServiceImpl.*;
import static feveid.recruitment.service.impl.RecruitmentRoundServiceImpl.ANOTHER_ROUND_OPEN;
import static feveid.recruitment.service.impl.RecruitmentRoundServiceImpl.DEPARTMENT_NOT_FOUND;
import static feveid.recruitment.service.impl.RecruitmentRoundServiceImpl.ROUND_ENDED;
import static feveid.recruitment.service.impl.RecruitmentRoundServiceImpl.ROUND_HAS_APPLICATIONS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Bài 20: tuyển CTV (requirements.md 1, 4.2). HR mở đợt tuyển, khách nộp đơn không cần tài khoản,
// HR/BCN đổi trạng thái APPLIED -> SCREENING -> INTERVIEW -> PASSED / REJECTED, Trưởng/Phó ban xem đơn vào ban mình
class RecruitmentTest extends ApiTestSupport {
    private static final String ROUNDS = "/api/recruitment/rounds";
    private static final String PUBLIC = "/api/public/recruitment";
    private static final String APPLY = "/api/public/recruitment/applications";

    @MockitoBean
    private Clock clock;
    @Autowired
    private RecruitmentApplicationRepository applicationRepository;
    @Autowired
    private RecruitmentRoundService roundService;
    @Autowired
    private RecruitmentApplicationService applicationService;

    private String hrToken;
    private String bcnToken;
    private String memberToken;
    private String mediaLeaderToken;
    private String mediaMemberToken;
    private Department media;
    private Department events;
    private Department logistics;

    @BeforeEach
    void setUp() throws Exception {
        cleanDatabase();
        setNow("2026-12-03T10:00");
        createMember("hr@feveid.test", AccountRole.HR, "Le Thi HR");
        createMember("bcn@feveid.test", AccountRole.PRESIDENT, "Pham BCN");
        createMember("an@feveid.test", AccountRole.MEMBER, "Nguyen Van An");
        media = createDepartment("Ban Truyền thông");
        events = createDepartment("Ban Sự kiện");
        logistics = createDepartment("Ban Hậu cần");
        join(createMember("leader@feveid.test", AccountRole.MEMBER, "Tran Truong Ban"), media,
                DepartmentPosition.LEADER);
        join(createMember("media@feveid.test", AccountRole.MEMBER, "Vo Thanh Vien"), media,
                DepartmentPosition.MEMBER);
        hrToken = tokenOf("hr@feveid.test");
        bcnToken = tokenOf("bcn@feveid.test");
        memberToken = tokenOf("an@feveid.test");
        mediaLeaderToken = tokenOf("leader@feveid.test");
        mediaMemberToken = tokenOf("media@feveid.test");
    }

    // ---------- Đợt tuyển ----------

    @Test
    void createRound_startsClosed() throws Exception {
        asUser(post(ROUNDS), roundJson("  Tuyển CTV Fall 2026  ", "2026-12-01T00:00:00+07:00",
                "2026-12-20T23:59:00+07:00", media.getId(), events.getId()), hrToken)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Tuyển CTV Fall 2026"))
                .andExpect(jsonPath("$.open").value(false))
                .andExpect(jsonPath("$.accepting").value(false))
                .andExpect(jsonPath("$.applicationCount").value(0))
                // Theo tên: "Ban Sự kiện" trước "Ban Truyền thông"
                .andExpect(jsonPath("$.departments[0].name").value("Ban Sự kiện"))
                .andExpect(jsonPath("$.departments[1].name").value("Ban Truyền thông"));
    }

    @Test
    void createRound_invalid_400() throws Exception {
        asUser(post(ROUNDS), roundJson(" ", "2026-12-01T00:00:00+07:00", "2026-12-20T00:00:00+07:00",
                media.getId()), hrToken).andExpect(status().isBadRequest());
        asUser(post(ROUNDS), roundJson("A", "2026-12-20T00:00:00+07:00", "2026-12-01T00:00:00+07:00",
                media.getId()), hrToken).andExpect(status().isBadRequest());
        asUser(post(ROUNDS), roundJson("A", "2026-12-01T00:00:00+07:00", "2026-12-20T00:00:00+07:00"), hrToken)
                .andExpect(status().isBadRequest());
        asUser(post(ROUNDS), roundJson("A", "2026-12-01T00:00:00+07:00", "2026-12-20T00:00:00+07:00",
                media.getId(), 999999L), hrToken)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(DEPARTMENT_NOT_FOUND));
    }

    @Test
    void rounds_permissions() throws Exception {
        long id = createRound("Đợt 1", media.getId());
        mockMvc.perform(get(ROUNDS)).andExpect(status().isUnauthorized());
        asUser(get(ROUNDS), null, memberToken).andExpect(status().isForbidden());
        asUser(get(ROUNDS), null, mediaMemberToken).andExpect(status().isForbidden());
        // Trưởng ban xem được (để chọn đợt) nhưng không sửa được
        asUser(get(ROUNDS), null, mediaLeaderToken).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        asUser(patch(ROUNDS + "/" + id + "/open"), "{\"open\": true}", mediaLeaderToken)
                .andExpect(status().isForbidden());
        asUser(post(ROUNDS), roundJson("B", "2026-12-01T00:00:00+07:00", "2026-12-20T00:00:00+07:00",
                media.getId()), mediaLeaderToken).andExpect(status().isForbidden());
        asUser(get(ROUNDS), null, bcnToken).andExpect(status().isOk());
    }

    @Test
    void openRound_showsOnPublicPage() throws Exception {
        long id = createRound("Đợt 1", media.getId(), events.getId());
        mockMvc.perform(get(PUBLIC)).andExpect(status().isNoContent());

        open(id, true).andExpect(status().isOk())
                .andExpect(jsonPath("$.open").value(true))
                .andExpect(jsonPath("$.accepting").value(true));

        mockMvc.perform(get(PUBLIC))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.accepting").value(true))
                .andExpect(jsonPath("$.departments", hasSize(2)))
                .andExpect(jsonPath("$.applicationCount").doesNotExist());

        open(id, false).andExpect(status().isOk());
        mockMvc.perform(get(PUBLIC)).andExpect(status().isNoContent());
    }

    @Test
    void openRound_beforeOpensAt_publicButNotAccepting() throws Exception {
        long id = createRound("Đợt sau", "2026-12-10T00:00:00+07:00", "2026-12-20T00:00:00+07:00", media.getId());
        open(id, true).andExpect(status().isOk());

        mockMvc.perform(get(PUBLIC)).andExpect(status().isOk()).andExpect(jsonPath("$.accepting").value(false));
        apply(id, media.getId(), "x@gmail.com")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ROUND_NOT_ACCEPTING));

        setNow("2026-12-10T00:00");
        mockMvc.perform(get(PUBLIC)).andExpect(jsonPath("$.accepting").value(true));
        apply(id, media.getId(), "x@gmail.com").andExpect(status().isCreated());

        // Đúng giờ đóng đơn là hết nhận
        setNow("2026-12-20T00:00");
        apply(id, media.getId(), "y@gmail.com").andExpect(status().isConflict());
    }

    @Test
    void openSecondRound_409_untilFirstClosed() throws Exception {
        long first = createRound("Đợt 1", media.getId());
        long second = createRound("Đợt 2", events.getId());
        open(first, true).andExpect(status().isOk());

        open(second, true)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ANOTHER_ROUND_OPEN));
        // Mở lại đợt đang mở thì không sao
        open(first, true).andExpect(status().isOk());

        open(first, false).andExpect(status().isOk());
        open(second, true).andExpect(status().isOk());
    }

    @Test
    void openEndedRound_409() throws Exception {
        long id = createRound("Đợt cũ", "2026-11-01T00:00:00+07:00", "2026-11-30T00:00:00+07:00", media.getId());
        open(id, true).andExpect(status().isConflict()).andExpect(jsonPath("$.message").value(ROUND_ENDED));
    }

    @Test
    void updateRound_replacesDepartments_keepsOldApplications() throws Exception {
        long id = openRound("Đợt 1", media.getId(), events.getId());
        apply(id, media.getId(), "x@gmail.com").andExpect(status().isCreated());

        asUser(put(ROUNDS + "/" + id), roundJson("Đợt 1 (lùi hạn)", "2026-12-01T00:00:00+07:00",
                "2026-12-31T00:00:00+07:00", events.getId(), logistics.getId()), hrToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Đợt 1 (lùi hạn)"))
                .andExpect(jsonPath("$.open").value(true))
                .andExpect(jsonPath("$.departments", hasSize(2)))
                .andExpect(jsonPath("$.applicationCount").value(1));

        apply(id, media.getId(), "y@gmail.com")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(DEPARTMENT_NOT_RECRUITING));
        apply(id, logistics.getId(), "y@gmail.com").andExpect(status().isCreated());
        asUser(get(ROUNDS + "/" + id + "/applications"), null, hrToken).andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void deleteRound_onlyWithoutApplications() throws Exception {
        long empty = createRound("Đợt nháp", media.getId());
        asUser(delete(ROUNDS + "/" + empty), null, hrToken).andExpect(status().isNoContent());
        asUser(get(ROUNDS + "/" + empty), null, hrToken).andExpect(status().isNotFound());

        long used = openRound("Đợt 1", media.getId());
        apply(used, media.getId(), "x@gmail.com").andExpect(status().isCreated());
        asUser(delete(ROUNDS + "/" + used), null, hrToken)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ROUND_HAS_APPLICATIONS));
    }

    @Test
    void roundList_newestFirst_withCounts() throws Exception {
        long older = createRound("Đợt cũ", "2026-09-01T00:00:00+07:00", "2026-09-30T00:00:00+07:00", media.getId());
        long current = openRound("Đợt 1", media.getId());
        apply(current, media.getId(), "x@gmail.com");
        apply(current, media.getId(), "y@gmail.com");

        asUser(get(ROUNDS), null, hrToken)
                .andExpect(jsonPath("$[0].id").value(current))
                .andExpect(jsonPath("$[0].applicationCount").value(2))
                .andExpect(jsonPath("$[1].id").value(older))
                .andExpect(jsonPath("$[1].applicationCount").value(0));
    }

    // ---------- Khách nộp đơn ----------

    @Test
    void submit_savesApplication_withoutAccount() throws Exception {
        long id = openRound("Tuyển CTV Fall 2026", media.getId());

        mockMvc.perform(post(APPLY).contentType(MediaType.APPLICATION_JSON).content("""
                        {"roundId": %d, "departmentId": %d, "fullName": "  Le Ung Vien ", "email": " uv@gmail.com ",
                         "phone": "0912 345 678", "studentCode": "", "school": "FPT University", "major": "SE",
                         "cohort": "K20", "introduction": "Mình thích chụp ảnh", "cvUrl": "", "website": ""}
                        """.formatted(id, media.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roundName").value("Tuyển CTV Fall 2026"))
                .andExpect(jsonPath("$.departmentName").value("Ban Truyền thông"))
                .andExpect(jsonPath("$.email").value("uv@gmail.com"));

        long applicationId = singleApplicationId(id);
        asUser(get("/api/recruitment/applications/" + applicationId), null, hrToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Le Ung Vien"))
                .andExpect(jsonPath("$.phone").value("0912345678"))
                .andExpect(jsonPath("$.studentCode").doesNotExist())
                .andExpect(jsonPath("$.cvUrl").doesNotExist())
                .andExpect(jsonPath("$.status").value("APPLIED"))
                .andExpect(jsonPath("$.roundName").value("Tuyển CTV Fall 2026"))
                .andExpect(jsonPath("$.manageable").value(true));
    }

    @Test
    void submit_invalid_400() throws Exception {
        long id = openRound("Đợt 1", media.getId());
        apply(id, media.getId(), "not-an-email").andExpect(status().isBadRequest());
        mockMvc.perform(post(APPLY).contentType(MediaType.APPLICATION_JSON).content("""
                        {"roundId": %d, "departmentId": %d, "fullName": "A", "email": "a@gmail.com",
                         "phone": "12345", "school": "FPT", "major": "SE", "cohort": "K20", "introduction": "x"}
                        """.formatted(id, media.getId())))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post(APPLY).contentType(MediaType.APPLICATION_JSON).content("""
                        {"roundId": %d, "departmentId": %d, "fullName": "A", "email": "a@gmail.com",
                         "phone": "0912345678", "school": "FPT", "major": "SE", "cohort": "K20", "introduction": " ",
                         "cvUrl": "drive.google.com/x"}
                        """.formatted(id, media.getId())))
                .andExpect(status().isBadRequest());
        assertThat(applicationRepository.count()).isZero();
    }

    @Test
    void submit_departmentNotRecruiting_400() throws Exception {
        long id = openRound("Đợt 1", media.getId());
        apply(id, logistics.getId(), "x@gmail.com")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(DEPARTMENT_NOT_RECRUITING));
    }

    @Test
    void submit_roundNotOpen_409_unknownRound_404() throws Exception {
        long closed = createRound("Đợt chưa mở", media.getId());
        apply(closed, media.getId(), "x@gmail.com")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(ROUND_NOT_ACCEPTING));
        apply(999999L, media.getId(), "x@gmail.com").andExpect(status().isNotFound());
    }

    @Test
    void submit_sameEmailTwice_409_ignoringCase_butAllowedInNextRound() throws Exception {
        long first = openRound("Đợt 1", media.getId());
        apply(first, media.getId(), "uv@gmail.com").andExpect(status().isCreated());
        apply(first, media.getId(), "UV@Gmail.com")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(EMAIL_ALREADY_APPLIED));

        open(first, false);
        long second = openRound("Đợt 2", media.getId());
        apply(second, media.getId(), "uv@gmail.com").andExpect(status().isCreated());
    }

    @Test
    void submit_honeypotFilled_looksSuccessful_butNotSaved() throws Exception {
        long id = openRound("Đợt 1", media.getId());
        mockMvc.perform(post(APPLY).contentType(MediaType.APPLICATION_JSON)
                        .content(applicationJson(id, media.getId(), "bot@spam.com", "Bot", "https://spam.com")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.departmentName").value("Ban Truyền thông"));
        assertThat(applicationRepository.count()).isZero();
    }

    // ---------- Xem đơn ----------

    @Test
    void list_filtersByDepartmentAndStatus_newestFirst() throws Exception {
        long id = openRound("Đợt 1", media.getId(), events.getId());
        apply(id, media.getId(), "a@gmail.com");
        apply(id, events.getId(), "b@gmail.com");
        apply(id, media.getId(), "c@gmail.com");
        changeStatus(idOf("a@gmail.com"), "SCREENING", null).andExpect(status().isOk());

        String list = ROUNDS + "/" + id + "/applications";
        asUser(get(list), null, hrToken)
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].email").value("c@gmail.com"))
                .andExpect(jsonPath("$[2].email").value("a@gmail.com"));
        asUser(get(list + "?departmentId=" + media.getId()), null, hrToken)
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].departmentName").value("Ban Truyền thông"));
        asUser(get(list + "?departmentId=" + media.getId() + "&status=SCREENING"), null, bcnToken)
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].email").value("a@gmail.com"));
        asUser(get(ROUNDS + "/999999/applications"), null, hrToken).andExpect(status().isNotFound());
    }

    @Test
    void departmentLeader_seesOnlyOwnDepartment_readOnly() throws Exception {
        long id = openRound("Đợt 1", media.getId(), events.getId());
        apply(id, media.getId(), "a@gmail.com");
        apply(id, events.getId(), "b@gmail.com");
        String list = ROUNDS + "/" + id + "/applications";

        asUser(get(list), null, mediaLeaderToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].email").value("a@gmail.com"));
        asUser(get(list + "?departmentId=" + events.getId()), null, mediaLeaderToken)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(OTHER_DEPARTMENT));

        asUser(get("/api/recruitment/applications/" + idOf("a@gmail.com")), null, mediaLeaderToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.manageable").value(false));
        asUser(get("/api/recruitment/applications/" + idOf("b@gmail.com")), null, mediaLeaderToken)
                .andExpect(status().isNotFound());
        asUser(patch("/api/recruitment/applications/" + idOf("a@gmail.com") + "/status"),
                "{\"status\": \"SCREENING\"}", mediaLeaderToken).andExpect(status().isForbidden());

        // Thành viên thường của ban, member không có ban: không xem được
        asUser(get(list), null, mediaMemberToken).andExpect(status().isForbidden());
        asUser(get("/api/recruitment/applications/" + idOf("a@gmail.com")), null, memberToken)
                .andExpect(status().isForbidden());
    }

    // ---------- Đổi trạng thái ----------

    @Test
    void changeStatus_forwardAndSkip_butNeverBack() throws Exception {
        long id = openRound("Đợt 1", media.getId());
        apply(id, media.getId(), "a@gmail.com");
        long app = idOf("a@gmail.com");

        changeStatus(app, "INTERVIEW", "Hẹn phỏng vấn thứ 7")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INTERVIEW"))
                .andExpect(jsonPath("$.note").value("Hẹn phỏng vấn thứ 7"));
        changeStatus(app, "SCREENING", null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(INVALID_TRANSITION));
        changeStatus(app, "PASSED", "Phỏng vấn tốt").andExpect(status().isOk());
    }

    @Test
    void changeStatus_finalIsLocked_butNoteEditable() throws Exception {
        long id = openRound("Đợt 1", media.getId());
        apply(id, media.getId(), "a@gmail.com");
        long app = idOf("a@gmail.com");

        changeStatus(app, "REJECTED", "Không phù hợp").andExpect(status().isOk());
        changeStatus(app, "PASSED", null).andExpect(status().isConflict());
        changeStatus(app, "INTERVIEW", null).andExpect(status().isConflict());
        // Giữ nguyên trạng thái = chỉ sửa ghi chú
        changeStatus(app, "REJECTED", "Hẹn đợt sau")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.note").value("Hẹn đợt sau"));
    }

    @Test
    void changeStatus_errors() throws Exception {
        long id = openRound("Đợt 1", media.getId());
        apply(id, media.getId(), "a@gmail.com");
        changeStatus(999999L, "SCREENING", null).andExpect(status().isNotFound());
        changeStatus(idOf("a@gmail.com"), "WHATEVER", null).andExpect(status().isBadRequest());
        asUser(patch("/api/recruitment/applications/" + idOf("a@gmail.com") + "/status"),
                "{\"status\": \"SCREENING\"}", memberToken).andExpect(status().isForbidden());
    }

    // ---------- CSV ----------

    @Test
    void export_csv_escapesFormulas_andRespectsScope() throws Exception {
        long id = openRound("Đợt 1", media.getId(), events.getId());
        mockMvc.perform(post(APPLY).contentType(MediaType.APPLICATION_JSON)
                .content(applicationJson(id, media.getId(), "a@gmail.com", "=HYPERLINK(\\\"http://x\\\")", "")))
                .andExpect(status().isCreated());
        apply(id, events.getId(), "b@gmail.com");

        byte[] body = asUser(get(ROUNDS + "/" + id + "/applications/export"), null, hrToken)
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("text/csv")))
                .andExpect(header().string("Content-Disposition", containsString("ung-vien-dot-" + id + ".csv")))
                .andReturn().getResponse().getContentAsByteArray();
        String csv = new String(body, StandardCharsets.UTF_8);
        assertThat(csv).startsWith("﻿" + CSV_HEADER + "\r\n");
        assertThat(csv.split("\r\n")).hasSize(3);
        assertThat(csv).contains("\"'=HYPERLINK(\"\"http://x\"\")\"").contains("\"Đã nộp\"");

        String leaderCsv = new String(asUser(get(ROUNDS + "/" + id + "/applications/export"), null, mediaLeaderToken)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
        assertThat(leaderCsv).contains("a@gmail.com").doesNotContain("b@gmail.com");
    }

    // ---------- Gửi cùng lúc ----------

    // Bấm "Nộp" 2 lần liền (hoặc 2 tab): chỉ một đơn được lưu
    @Test
    void race_sameEmailTwice_onlyOneSaved() throws Exception {
        long id = openRound("Đợt 1", media.getId());
        for (int round = 0; round < 10; round++) {
            String email = "uv" + round + "@gmail.com";
            ApplicationRequest request = new ApplicationRequest(id, media.getId(), "Ung Vien", email, "0912345678",
                    null, "FPT", "SE", "K20", "Giới thiệu", null, null);

            List<Boolean> results = race(List.of(
                    () -> applicationService.submit(request),
                    () -> applicationService.submit(request)));

            assertThat(results).as("vòng %d", round).containsExactlyInAnyOrder(true, false);
        }
        assertThat(applicationRepository.count()).isEqualTo(10);
    }

    // 2 HR cùng mở 2 đợt khác nhau: chỉ một đợt được mở (unique index V24 + flush bắt lỗi thành 409)
    @Test
    void race_openTwoRounds_onlyOneOpen() throws Exception {
        for (int round = 0; round < 10; round++) {
            long first = createRound("A" + round, media.getId());
            long second = createRound("B" + round, media.getId());

            List<Boolean> results = race(List.of(
                    () -> roundService.changeOpen(first, new RoundOpenRequest(true)),
                    () -> roundService.changeOpen(second, new RoundOpenRequest(true))));

            assertThat(results).as("vòng %d", round).containsExactlyInAnyOrder(true, false);
            assertThat(jdbcTemplate.queryForObject(
                    "SELECT count(*) FROM recruitment_rounds WHERE is_open", Long.class)).isEqualTo(1);
            jdbcTemplate.update("UPDATE recruitment_rounds SET is_open = FALSE");
        }
    }

    // ---------- Hỗ trợ ----------

    private String roundJson(String name, String opensAt, String closesAt, Long... departmentIds) {
        List<String> ids = new ArrayList<>();
        for (Long departmentId : departmentIds) {
            ids.add(String.valueOf(departmentId));
        }
        return """
                {"name": "%s", "description": "Mô tả", "opensAt": "%s", "closesAt": "%s", "departmentIds": [%s]}
                """.formatted(name, opensAt, closesAt, String.join(", ", ids));
    }

    // Mặc định nhận đơn 01/12 – 20/12/2026 (hôm nay 03/12)
    private long createRound(String name, Long... departmentIds) throws Exception {
        return createRound(name, "2026-12-01T00:00:00+07:00", "2026-12-20T23:59:00+07:00", departmentIds);
    }

    private long createRound(String name, String opensAt, String closesAt, Long... departmentIds) throws Exception {
        String body = asUser(post(ROUNDS), roundJson(name, opensAt, closesAt, departmentIds), hrToken)
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private long openRound(String name, Long... departmentIds) throws Exception {
        long id = createRound(name, departmentIds);
        open(id, true).andExpect(status().isOk());
        return id;
    }

    private ResultActions open(long roundId, boolean open) throws Exception {
        return asUser(patch(ROUNDS + "/" + roundId + "/open"), "{\"open\": " + open + "}", hrToken);
    }

    private String applicationJson(long roundId, long departmentId, String email, String fullName, String website) {
        return """
                {"roundId": %d, "departmentId": %d, "fullName": "%s", "email": "%s", "phone": "0912345678",
                 "studentCode": "SE180001", "school": "FPT University", "major": "Kỹ thuật phần mềm", "cohort": "K20",
                 "introduction": "Mình muốn học tổ chức sự kiện", "cvUrl": "https://drive.google.com/cv",
                 "website": "%s"}
                """.formatted(roundId, departmentId, fullName, email, website);
    }

    // Khách nộp đơn: không đăng nhập
    private ResultActions apply(long roundId, long departmentId, String email) throws Exception {
        return mockMvc.perform(post(APPLY).contentType(MediaType.APPLICATION_JSON)
                .content(applicationJson(roundId, departmentId, email, "Ung Vien", "")));
    }

    private ResultActions changeStatus(long applicationId, String status, String note) throws Exception {
        String json = note == null
                ? "{\"status\": \"%s\"}".formatted(status)
                : "{\"status\": \"%s\", \"note\": \"%s\"}".formatted(status, note);
        return asUser(patch("/api/recruitment/applications/" + applicationId + "/status"), json, hrToken);
    }

    private long idOf(String email) {
        return jdbcTemplate.queryForObject("SELECT id FROM recruitment_applications WHERE email = ?", Long.class,
                email);
    }

    private long singleApplicationId(long roundId) {
        return jdbcTemplate.queryForObject("SELECT id FROM recruitment_applications WHERE round_id = ?", Long.class,
                roundId);
    }

    private void join(Member member, Department department, DepartmentPosition position) {
        membershipRepository.save(DepartmentMembership.builder()
                .member(member).department(department).position(position)
                .startDate(LocalDate.of(2026, 9, 1)).build());
    }

    // Chạy các việc CÙNG LÚC (bắn súng xuất phát), trả về true = thành công, false = bị từ chối 409
    private List<Boolean> race(List<Callable<?>> actions) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(actions.size());
        CountDownLatch startGun = new CountDownLatch(1);
        try {
            List<Future<Boolean>> futures = new ArrayList<>();
            for (Callable<?> action : actions) {
                futures.add(pool.submit(() -> {
                    startGun.await();
                    try {
                        action.call();
                        return true;
                    } catch (ConflictException e) {
                        return false;
                    }
                }));
            }
            startGun.countDown();
            List<Boolean> results = new ArrayList<>();
            for (Future<Boolean> future : futures) {
                results.add(future.get(30, TimeUnit.SECONDS));
            }
            return results;
        } finally {
            pool.shutdownNow();
        }
    }

    private ResultActions asUser(MockHttpServletRequestBuilder request, String json, String token)
            throws Exception {
        request.header("Authorization", "Bearer " + token);
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mockMvc.perform(request);
    }

    private void setNow(String vnLocalDateTime) {
        when(clock.getZone()).thenReturn(TimeConfig.CLUB_ZONE);
        when(clock.instant()).thenReturn(
                LocalDateTime.parse(vnLocalDateTime).atZone(TimeConfig.CLUB_ZONE).toInstant());
    }
}
