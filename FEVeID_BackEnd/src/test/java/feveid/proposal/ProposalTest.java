package feveid.proposal;

import com.jayway.jsonpath.JsonPath;
import feveid.account.enums.AccountRole;
import feveid.common.config.TimeConfig;
import feveid.common.exception.ConflictException;
import feveid.department.entity.Department;
import feveid.event.entity.EventStaff;
import feveid.event.enums.StaffRole;
import feveid.event.repository.EventStaffRepository;
import feveid.proposal.dto.ProposalDecisionRequest;
import feveid.proposal.enums.ProposalDecision;
import feveid.proposal.enums.ProposalStatus;
import feveid.proposal.repository.EventProposalRepository;
import feveid.proposal.service.ProposalService;
import feveid.support.ApiTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static feveid.proposal.service.impl.ProposalServiceImpl.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Bài 19: Event Proposal (requirements.md 2.5, 5.3).
// DRAFT -> SUBMITTED -> UNDER_REVIEW -> APPROVED / REJECTED, hoặc REVISION_REQUIRED -> sửa -> SUBMITTED
class ProposalTest extends ApiTestSupport {
    private static final String BASE = "/api/proposals";

    @MockitoBean
    private Clock clock;
    @Autowired
    private EventProposalRepository proposalRepository;
    @Autowired
    private EventStaffRepository eventStaffRepository;
    @Autowired
    private ProposalService proposalService;

    private long anId;
    private long bcnId;
    private long bcn2Id;
    private String anToken;
    private String binhToken;
    private String hrToken;
    private String bcnToken;
    private String bcn2Token;
    private Department planning;

    @BeforeEach
    void setUp() throws Exception {
        cleanDatabase();
        setNow("2026-12-03T10:00");
        anId = createMember("an@feveid.test", AccountRole.MEMBER, "Nguyen Van An").getId();
        createMember("binh@feveid.test", AccountRole.MEMBER, "Tran Thi Binh");
        createMember("hr@feveid.test", AccountRole.HR, "Le Thi HR");
        bcnId = createMember("bcn@feveid.test", AccountRole.PRESIDENT, "Pham BCN").getId();
        bcn2Id = createMember("bcn2@feveid.test", AccountRole.PRESIDENT, "Vo BCN Hai").getId();
        anToken = tokenOf("an@feveid.test");
        binhToken = tokenOf("binh@feveid.test");
        hrToken = tokenOf("hr@feveid.test");
        bcnToken = tokenOf("bcn@feveid.test");
        bcn2Token = tokenOf("bcn2@feveid.test");
        planning = createDepartment("Ban Kế hoạch");
    }

    // ---------- Tạo / sửa / xóa bản nháp ----------

    @Test
    void create_onlyTitle_savesDraft() throws Exception {
        asUser(post(BASE), "{\"title\": \"  Đêm nhạc  \", \"objective\": \"  \"}", anToken)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Đêm nhạc"))
                .andExpect(jsonPath("$.objective").value(nullValue()))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.proposerName").value("Nguyen Van An"))
                .andExpect(jsonPath("$.submittedAt").value(nullValue()))
                .andExpect(jsonPath("$.editable").value(true))
                .andExpect(jsonPath("$.reviews").isEmpty());
    }

    @Test
    void create_fullContent_returnsEverything() throws Exception {
        asUser(post(BASE), fullJson("Đêm nhạc"), anToken)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.expectedLocation").value("Hội trường A"))
                .andExpect(jsonPath("$.expectedParticipants").value(200))
                .andExpect(jsonPath("$.estimatedBudget").value(5_000_000))
                .andExpect(jsonPath("$.departmentName").value("Ban Kế hoạch"))
                .andExpect(jsonPath("$.planDocumentUrl").value("https://docs.google.com/document/d/abc"))
                .andExpect(jsonPath("$.expectedStartAt").value("2027-01-10T01:00:00Z"));
    }

    @Test
    void create_invalid_400() throws Exception {
        asUser(post(BASE), "{\"title\": \"   \"}", anToken).andExpect(status().isBadRequest());
        asUser(post(BASE), "{\"title\": \"A\", \"planDocumentUrl\": \"drive.google.com/x\"}", anToken)
                .andExpect(status().isBadRequest());
        asUser(post(BASE), """
                {"title": "A", "expectedStartAt": "2027-01-10T08:00:00+07:00",
                 "expectedEndAt": "2027-01-10T07:00:00+07:00"}
                """, anToken).andExpect(status().isBadRequest());
        asUser(post(BASE), "{\"title\": \"A\", \"departmentId\": 999999}", anToken)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(DEPARTMENT_NOT_FOUND));
    }

    @Test
    void notLoggedIn_401() throws Exception {
        mockMvc.perform(get(BASE + "/mine")).andExpect(status().isUnauthorized());
    }

    @Test
    void mine_onlyOwnProposals() throws Exception {
        create(anToken, "Của An 1");
        create(binhToken, "Của Bình");
        create(anToken, "Của An 2");

        asUser(get(BASE + "/mine"), null, anToken).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].title").value("Của An 2"))
                .andExpect(jsonPath("$[1].title").value("Của An 1"));
    }

    @Test
    void update_draft_ok_andOthersGet404() throws Exception {
        long id = create(anToken, "Bản đầu");

        asUser(put(BASE + "/" + id), fullJson("Bản sửa"), anToken).andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Bản sửa"))
                .andExpect(jsonPath("$.status").value("DRAFT"));
        asUser(put(BASE + "/" + id), fullJson("Bình sửa"), binhToken).andExpect(status().isNotFound());
        asUser(get(BASE + "/" + id), null, binhToken).andExpect(status().isNotFound());
    }

    @Test
    void draft_isPrivate_presidentGets404() throws Exception {
        long id = create(anToken, "Bí mật");

        asUser(get(BASE + "/" + id), null, bcnToken).andExpect(status().isNotFound());
        asUser(post(BASE + "/" + id + "/claim"), null, bcnToken).andExpect(status().isNotFound());
        asUser(get(BASE + "?filter=ALL"), null, bcnToken).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void delete_onlyDraft() throws Exception {
        long draft = create(anToken, "Nháp");
        long sent = submitted(anToken, "Đã gửi");

        asUser(delete(BASE + "/" + draft), null, binhToken).andExpect(status().isNotFound());
        asUser(delete(BASE + "/" + draft), null, anToken).andExpect(status().isNoContent());
        asUser(delete(BASE + "/" + sent), null, anToken).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(NOT_DELETABLE));
        assertThat(proposalRepository.findById(draft)).isEmpty();
    }

    // ---------- Gửi ----------

    @Test
    void submit_incomplete_400_listsMissingFields() throws Exception {
        long id = create(anToken, "Thiếu nhiều thứ");

        asUser(post(BASE + "/" + id + "/submit"), null, anToken).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value(INCOMPLETE + "mục tiêu, kế hoạch, thời gian dự kiến, địa điểm"));
        assertThat(statusOf(id)).isEqualTo(ProposalStatus.DRAFT);
    }

    @Test
    void submit_complete_locksEditing_andNotifiesEveryPresident() throws Exception {
        long id = create(anToken, fullJson("Đêm nhạc"));

        asUser(post(BASE + "/" + id + "/submit"), null, anToken).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.submittedAt").value("2026-12-03T03:00:00Z"))
                .andExpect(jsonPath("$.editable").value(false));

        assertThat(notificationTitles(bcnId)).containsExactly("Đề xuất sự kiện mới: Đêm nhạc");
        assertThat(notificationTitles(bcn2Id)).containsExactly("Đề xuất sự kiện mới: Đêm nhạc");
        asUser(put(BASE + "/" + id), fullJson("Sửa lén"), anToken).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(NOT_EDITABLE));
        asUser(post(BASE + "/" + id + "/submit"), null, anToken).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(NOT_SUBMITTABLE));
    }

    @Test
    void presidentProposing_isNotNotifiedAboutOwnProposal() throws Exception {
        submitted(bcnToken, "BCN tự đề xuất");

        assertThat(notificationTitles(bcnId)).isEmpty();
        assertThat(notificationTitles(bcn2Id)).hasSize(1);
    }

    // ---------- Quyền duyệt ----------

    @Test
    void memberAndHr_cannotReview_403() throws Exception {
        long id = submitted(anToken, "Đêm nhạc");

        for (String token : List.of(binhToken, hrToken)) {
            asUser(get(BASE), null, token).andExpect(status().isForbidden());
            asUser(post(BASE + "/" + id + "/claim"), null, token).andExpect(status().isForbidden());
            asUser(post(BASE + "/" + id + "/decision"), decisionJson("APPROVED", null), token)
                    .andExpect(status().isForbidden());
        }
        // HR không xem được đề xuất của người khác (chốt 03/12: chỉ BCN)
        asUser(get(BASE + "/" + id), null, hrToken).andExpect(status().isNotFound());
        asUser(get(BASE + "/" + id), null, bcnToken).andExpect(status().isOk())
                .andExpect(jsonPath("$.editable").value(false))
                .andExpect(jsonPath("$.proposerEmail").value("an@feveid.test"));
    }

    @Test
    void list_filters() throws Exception {
        long pending = submitted(anToken, "Chờ");
        setNow("2026-12-03T10:05");
        long claimed = submitted(binhToken, "Đã nhận");
        claim(claimed, bcnToken);
        long rejected = submitted(anToken, "Bị từ chối");
        claim(rejected, bcnToken);
        decide(rejected, "REJECTED", "Trùng lịch thi", bcnToken);
        create(anToken, "Nháp không bao giờ hiện");

        asUser(get(BASE), null, bcnToken).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(claimed))
                .andExpect(jsonPath("$[0].status").value("UNDER_REVIEW"))
                .andExpect(jsonPath("$[0].reviewerName").value("Pham BCN"))
                .andExpect(jsonPath("$[1].id").value(pending));
        asUser(get(BASE + "?filter=DECIDED"), null, bcnToken)
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("REJECTED"));
        asUser(get(BASE + "?filter=ALL"), null, bcnToken).andExpect(jsonPath("$.length()").value(3));
    }

    // ---------- Nhận duyệt / quyết định ----------

    @Test
    void claim_movesToUnderReview_onlyOnce() throws Exception {
        long id = submitted(anToken, "Đêm nhạc");

        claim(id, bcnToken).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNDER_REVIEW"))
                .andExpect(jsonPath("$.reviewerName").value("Pham BCN"));
        claim(id, bcn2Token).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(NOT_CLAIMABLE));
    }

    @Test
    void decide_beforeClaim_409() throws Exception {
        long id = submitted(anToken, "Đêm nhạc");

        decide(id, "APPROVED", null, bcnToken).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(NOT_UNDER_REVIEW));
    }

    @Test
    void decide_rejectOrRevisionWithoutFeedback_400() throws Exception {
        long id = submitted(anToken, "Đêm nhạc");
        claim(id, bcnToken);

        decide(id, "REJECTED", "   ", bcnToken).andExpect(status().isBadRequest());
        decide(id, "REVISION_REQUIRED", null, bcnToken).andExpect(status().isBadRequest());
        decide(id, null, "x", bcnToken).andExpect(status().isBadRequest());
        assertThat(statusOf(id)).isEqualTo(ProposalStatus.UNDER_REVIEW);
    }

    // Người nhận duyệt vắng mặt thì BCN khác vẫn quyết định được; lịch sử ghi người thật sự quyết định
    @Test
    void anotherPresident_canDecide() throws Exception {
        long id = submitted(anToken, "Đêm nhạc");
        claim(id, bcnToken);

        decide(id, "REJECTED", "Không phù hợp", bcn2Token).andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewerName").value("Vo BCN Hai"))
                .andExpect(jsonPath("$.reviews[0].reviewerName").value("Vo BCN Hai"));
    }

    @Test
    void revisionRound_editResubmit_thenApprove_keepsFullHistory() throws Exception {
        long id = submitted(anToken, "Đêm nhạc");
        claim(id, bcnToken);
        setNow("2026-12-03T11:00");
        decide(id, "REVISION_REQUIRED", "Bổ sung ngân sách chi tiết", bcnToken).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REVISION_REQUIRED"));

        // Người đề xuất thấy nhận xét, được sửa lại
        asUser(get(BASE + "/" + id), null, anToken)
                .andExpect(jsonPath("$.editable").value(true))
                .andExpect(jsonPath("$.reviews.length()").value(1))
                .andExpect(jsonPath("$.reviews[0].decision").value("REVISION_REQUIRED"))
                .andExpect(jsonPath("$.reviews[0].feedback").value("Bổ sung ngân sách chi tiết"));
        assertThat(notificationTitles(anId)).containsExactly("Đề xuất \"Đêm nhạc\" cần chỉnh sửa");
        asUser(put(BASE + "/" + id), fullJson("Đêm nhạc (bản 2)"), anToken).andExpect(status().isOk());

        // Gửi lại: chờ nhận duyệt từ đầu, BCN được báo là bản đã chỉnh sửa
        setNow("2026-12-03T12:00");
        asUser(post(BASE + "/" + id + "/submit"), null, anToken).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.submittedAt").value("2026-12-03T05:00:00Z"))
                .andExpect(jsonPath("$.reviewerName").value(nullValue()));
        assertThat(notificationTitles(bcn2Id)).contains("Đề xuất đã chỉnh sửa: Đêm nhạc (bản 2)");

        claim(id, bcn2Token);
        setNow("2026-12-03T13:00");
        decide(id, "APPROVED", null, bcn2Token).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.editable").value(false))
                .andExpect(jsonPath("$.reviews.length()").value(2))
                .andExpect(jsonPath("$.reviews[0].decision").value("REVISION_REQUIRED"))
                .andExpect(jsonPath("$.reviews[1].decision").value("APPROVED"))
                .andExpect(jsonPath("$.reviews[1].feedback").value(nullValue()));
    }

    @Test
    void approve_createsDraftEvent_prefilled_proposerOrganizes() throws Exception {
        long id = submitted(anToken, "Đêm nhạc");
        claim(id, bcnToken);

        String body = decide(id, "APPROVED", "Làm tốt", bcnToken).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long eventId = ((Number) JsonPath.read(body, "$.eventId")).longValue();

        asUser(get("/api/events/" + eventId), null, hrToken).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Đêm nhạc"))
                .andExpect(jsonPath("$.description").value("Gắn kết thành viên"))
                .andExpect(jsonPath("$.location").value("Hội trường A"))
                .andExpect(jsonPath("$.capacity").value(200))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.phases.length()").value(3))
                .andExpect(jsonPath("$.phases[0].kind").value("UPCOMING"))
                .andExpect(jsonPath("$.phases[1].startsAt").value("2027-01-10T01:00:00Z"))
                .andExpect(jsonPath("$.phases[2].startsAt").value("2027-01-10T10:00:00Z"));
        assertThat(eventRepository.findById(eventId).orElseThrow().getOwner().getId()).isEqualTo(anId);
        List<EventStaff> staff = eventStaffRepository.findByEventIdOrderByRoleAscMemberFullNameAsc(eventId);
        assertThat(staff).singleElement().satisfies(s -> {
            assertThat(s.getMember().getId()).isEqualTo(anId);
            assertThat(s.getRole()).isEqualTo(StaffRole.ORGANIZER);
        });
        assertThat(notificationTitles(anId)).containsExactly("Đề xuất \"Đêm nhạc\" đã được duyệt");
    }

    @Test
    void approve_expectedTimeAlreadyPassed_eventHasNoSchedule() throws Exception {
        long id = submitted(anToken, "Đêm nhạc");
        claim(id, bcnToken);
        setNow("2027-01-11T00:00");   // BCN duyệt quá muộn, sau ngày dự kiến

        String body = decide(id, "APPROVED", null, bcnToken).andReturn().getResponse().getContentAsString();
        long eventId = ((Number) JsonPath.read(body, "$.eventId")).longValue();

        asUser(get("/api/events/" + eventId), null, hrToken).andExpect(jsonPath("$.phases").isEmpty());
    }

    @Test
    void rejected_isFinal() throws Exception {
        long id = submitted(anToken, "Đêm nhạc");
        claim(id, bcnToken);
        decide(id, "REJECTED", "Trùng lịch thi", bcnToken).andExpect(status().isOk())
                .andExpect(jsonPath("$.eventId").value(nullValue()));

        asUser(put(BASE + "/" + id), fullJson("Cố sửa"), anToken).andExpect(status().isConflict());
        asUser(post(BASE + "/" + id + "/submit"), null, anToken).andExpect(status().isConflict());
        decide(id, "APPROVED", null, bcnToken).andExpect(status().isConflict());
        assertThat(eventRepository.count()).isZero();
        assertThat(notificationTitles(anId)).containsExactly("Đề xuất \"Đêm nhạc\" không được duyệt");
    }

    // Xóa bản nháp sự kiện vừa tạo: đề xuất vẫn APPROVED, chỉ mất liên kết (ON DELETE SET NULL)
    @Test
    void deletingCreatedEvent_keepsProposalApproved() throws Exception {
        long id = submitted(anToken, "Đêm nhạc");
        claim(id, bcnToken);
        String body = decide(id, "APPROVED", null, bcnToken).andReturn().getResponse().getContentAsString();
        long eventId = ((Number) JsonPath.read(body, "$.eventId")).longValue();

        asUser(delete("/api/events/" + eventId), null, hrToken).andExpect(status().isNoContent());

        asUser(get(BASE + "/" + id), null, anToken)
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.eventId").value(nullValue()));
    }

    @Test
    void clubDashboard_countsPendingProposals() throws Exception {
        submitted(anToken, "Chờ 1");
        claim(submitted(binhToken, "Chờ 2"), bcnToken);
        long done = submitted(anToken, "Xong");
        claim(done, bcnToken);
        decide(done, "REJECTED", "Không", bcnToken);
        create(anToken, "Nháp");

        asUser(get("/api/dashboard/club"), null, bcnToken).andExpect(status().isOk())
                .andExpect(jsonPath("$.pendingProposals").value(2));
    }

    // ---------- Đồng thời ----------

    // Không khóa dòng đề xuất thì cả 2 BCN cùng đọc thấy UNDER_REVIEW và cùng tạo sự kiện
    @Test
    void race_twoPresidentsApprove_onlyOneEvent() throws Exception {
        for (int round = 0; round < 10; round++) {
            long id = submitted(anToken, "Vòng " + round);
            claim(id, bcnToken);

            List<Boolean> results = race(List.of(
                    () -> proposalService.decide("bcn@feveid.test", id,
                            new ProposalDecisionRequest(ProposalDecision.APPROVED, null)),
                    () -> proposalService.decide("bcn2@feveid.test", id,
                            new ProposalDecisionRequest(ProposalDecision.APPROVED, null))));

            assertThat(results).as("vòng %d", round).containsExactlyInAnyOrder(true, false);
        }
        assertThat(eventRepository.count()).isEqualTo(10);
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM proposal_reviews", Long.class)).isEqualTo(10);
    }

    // Một BCN duyệt đúng lúc BCN khác yêu cầu sửa: chỉ một quyết định được ghi
    @Test
    void race_approveVsRevision_onlyOneDecision() throws Exception {
        for (int round = 0; round < 10; round++) {
            long id = submitted(anToken, "Vòng " + round);
            claim(id, bcnToken);

            List<Boolean> results = race(List.of(
                    () -> proposalService.decide("bcn@feveid.test", id,
                            new ProposalDecisionRequest(ProposalDecision.APPROVED, null)),
                    () -> proposalService.decide("bcn2@feveid.test", id,
                            new ProposalDecisionRequest(ProposalDecision.REVISION_REQUIRED, "Sửa lại"))));

            assertThat(results).as("vòng %d", round).containsExactlyInAnyOrder(true, false);
            ProposalStatus status = statusOf(id);
            boolean hasEvent = proposalRepository.findById(id).orElseThrow().getEvent() != null;
            assertThat(hasEvent).as("vòng %d", round).isEqualTo(status == ProposalStatus.APPROVED);
        }
    }

    @Test
    void race_twoPresidentsClaim_oneWins() throws Exception {
        long id = submitted(anToken, "Đêm nhạc");

        List<Boolean> results = race(List.of(
                () -> proposalService.claim("bcn@feveid.test", id),
                () -> proposalService.claim("bcn2@feveid.test", id)));

        assertThat(results).containsExactlyInAnyOrder(true, false);
        assertThat(statusOf(id)).isEqualTo(ProposalStatus.UNDER_REVIEW);
    }

    // ---------- Hỗ trợ ----------

    // Đủ mọi mục để gửi được. Dự kiến 10/01/2027 08:00–17:00 giờ VN
    private String fullJson(String title) {
        return """
                {"title": "%s", "objective": "Gắn kết thành viên", "planDescription": "Kế hoạch chi tiết...",
                 "expectedStartAt": "2027-01-10T08:00:00+07:00", "expectedEndAt": "2027-01-10T17:00:00+07:00",
                 "expectedLocation": "Hội trường A", "expectedParticipants": 200, "estimatedBudget": 5000000,
                 "departmentId": %d, "planDocumentUrl": "https://docs.google.com/document/d/abc"}
                """.formatted(title, planning.getId());
    }

    // Tham số là tên (chỉ có tên) hoặc cả JSON
    private long create(String token, String titleOrJson) throws Exception {
        String json = titleOrJson.startsWith("{") ? titleOrJson : "{\"title\": \"" + titleOrJson + "\"}";
        String body = asUser(post(BASE), json, token).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private long submitted(String token, String title) throws Exception {
        long id = create(token, fullJson(title));
        asUser(post(BASE + "/" + id + "/submit"), null, token).andExpect(status().isOk());
        return id;
    }

    private ResultActions claim(long id, String token) throws Exception {
        return asUser(post(BASE + "/" + id + "/claim"), null, token);
    }

    private ResultActions decide(long id, String decision, String feedback, String token) throws Exception {
        return asUser(post(BASE + "/" + id + "/decision"), decisionJson(decision, feedback), token);
    }

    private static String decisionJson(String decision, String feedback) {
        return "{\"decision\": %s, \"feedback\": %s}".formatted(
                decision == null ? "null" : "\"" + decision + "\"",
                feedback == null ? "null" : "\"" + feedback + "\"");
    }

    private ProposalStatus statusOf(long id) {
        return proposalRepository.findById(id).orElseThrow().getStatus();
    }

    // Tiêu đề các thông báo một người nhận được, cũ trước
    private List<String> notificationTitles(long memberId) {
        return jdbcTemplate.queryForList("""
                SELECT n.title FROM notifications n
                JOIN notification_recipients r ON r.notification_id = n.id
                WHERE r.member_id = ? ORDER BY n.id
                """, String.class, memberId);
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
