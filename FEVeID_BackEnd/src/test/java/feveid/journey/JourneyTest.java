package feveid.journey;

import feveid.account.enums.AccountRole;
import feveid.department.entity.Department;
import feveid.department.entity.DepartmentMembership;
import feveid.department.enums.DepartmentPosition;
import feveid.event.entity.Event;
import feveid.event.entity.EventPhase;
import feveid.event.enums.PhaseKind;
import feveid.member.entity.Member;
import feveid.point.entity.PointTransaction;
import feveid.point.enums.PointTransactionType;
import feveid.point.repository.PointTransactionRepository;
import feveid.support.ApiTestSupport;
import feveid.term.entity.Term;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static feveid.journey.service.impl.JourneyServiceImpl.MEMBER_NOT_FOUND;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// API Personal Journey (requirements.md 2.3, Bài 16.2): gom dữ liệu từ DB + quyền xem.
// Thứ tự/luật của timeline đã test kỹ ở JourneyTimelineTest; ở đây chỉ kiểm tra các nguồn được nối đúng
class JourneyTest extends ApiTestSupport {

    @Autowired
    private PointTransactionRepository pointTransactionRepository;

    private Member an;
    private String anToken;
    private String binhToken;
    private String hrToken;

    @BeforeEach
    void setUp() throws Exception {
        cleanDatabase();
        createMember("hr@feveid.test", AccountRole.HR, "Le Thi HR");
        an = createMember("an@feveid.test", AccountRole.MEMBER, "Nguyen Van An");
        createMember("binh@feveid.test", AccountRole.MEMBER, "Tran Binh");
        an.setJoinedAt(LocalDate.of(2026, 9, 5));
        an = memberRepository.save(an);
        hrToken = tokenOf("hr@feveid.test");
        anToken = tokenOf("an@feveid.test");
        binhToken = tokenOf("binh@feveid.test");

        // Ban: Truyền thông 10/09 → 01/10, rồi Sự kiện (Phó ban) từ 01/10
        Department media = createDepartment("Truyền thông");
        Department events = createDepartment("Sự kiện");
        membershipRepository.save(stint(media, DepartmentPosition.MEMBER, "2026-09-10", "2026-10-01"));
        membershipRepository.save(stint(events, DepartmentPosition.VICE_LEADER, "2026-10-01", null));

        // Sự kiện đã chốt: An tổ chức, kết thúc 00:30 ngày 15/11 giờ VN
        Term fall = termRepository.save(Term.builder().name("Fall 2026")
                .startDate(LocalDate.of(2026, 9, 1)).endDate(LocalDate.of(2026, 12, 31)).build());
        Event concert = Event.builder().name("Đêm nhạc").build();
        concert.replacePhases(List.of(
                EventPhase.builder().name("Sắp diễn ra").kind(PhaseKind.UPCOMING)
                        .startsAt(Instant.parse("2026-11-01T00:00:00Z")).build(),
                EventPhase.builder().name("Đang diễn ra").kind(PhaseKind.ONGOING)
                        .startsAt(Instant.parse("2026-11-14T12:00:00Z")).build(),
                EventPhase.builder().name("Đã kết thúc").kind(PhaseKind.COMPLETED)
                        .startsAt(Instant.parse("2026-11-14T17:30:00Z")).build()));
        concert = eventRepository.save(concert);
        pointTransactionRepository.save(PointTransaction.builder()
                .member(an).term(fall).event(concert).amount(4).type(PointTransactionType.ORGANIZE).build());
    }

    @Test
    void me_returnsAllSections_andMergedTimeline() throws Exception {
        // Đổi trạng thái qua API → có 1 dòng lịch sử (16.1), ngày = hôm nay
        mockMvc.perform(patch("/api/members/{id}/status", an.getId())
                        .header("Authorization", "Bearer " + hrToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"ACTIVE\"}"))
                .andExpect(status().isOk());

        asUser(get("/api/journey/me"), anToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Nguyen Van An"))
                .andExpect(jsonPath("$.joinedAt").value("2026-09-05"))
                .andExpect(jsonPath("$.memberStatus").value("ACTIVE"))
                .andExpect(jsonPath("$.departments.length()").value(2))
                .andExpect(jsonPath("$.departments[0].departmentName").value("Truyền thông"))
                .andExpect(jsonPath("$.departments[0].endDate").value("2026-10-01"))
                .andExpect(jsonPath("$.departments[1].position").value("VICE_LEADER"))
                .andExpect(jsonPath("$.departments[1].endDate").doesNotExist())
                .andExpect(jsonPath("$.changes.length()").value(1))
                .andExpect(jsonPath("$.changes[0].fromValue").value("CTV"))
                .andExpect(jsonPath("$.changes[0].changedByName").value("Le Thi HR"))
                .andExpect(jsonPath("$.events.length()").value(1))
                .andExpect(jsonPath("$.events[0].eventName").value("Đêm nhạc"))
                .andExpect(jsonPath("$.events[0].role").value("ORGANIZE"))
                .andExpect(jsonPath("$.events[0].points").value(4))
                .andExpect(jsonPath("$.events[0].termName").value("Fall 2026"))
                .andExpect(jsonPath("$.events[0].endedAt").value("2026-11-14T17:30:00Z"))
                // gia nhập, vào TT, rời TT, vào SK (01/10), sự kiện (15/11), đổi trạng thái (hôm nay, 01/12 trở đi)
                .andExpect(jsonPath("$.timeline.length()").value(6))
                .andExpect(jsonPath("$.timeline[0].kind").value("JOINED"))
                .andExpect(jsonPath("$.timeline[2].kind").value("DEPARTMENT_LEFT"))
                .andExpect(jsonPath("$.timeline[3].kind").value("DEPARTMENT_JOINED"))
                .andExpect(jsonPath("$.timeline[3].departmentName").value("Sự kiện"))
                .andExpect(jsonPath("$.timeline[4].kind").value("EVENT"))
                .andExpect(jsonPath("$.timeline[4].date").value("2026-11-15"))
                .andExpect(jsonPath("$.timeline[5].kind").value("STATUS_CHANGED"));
    }

    @Test
    void newMember_hasOnlyJoinedOnTimeline() throws Exception {
        asUser(get("/api/journey/me"), binhToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.departments.length()").value(0))
                .andExpect(jsonPath("$.events.length()").value(0))
                .andExpect(jsonPath("$.timeline.length()").value(1))
                .andExpect(jsonPath("$.timeline[0].kind").value("JOINED"));
    }

    @Test
    void hr_canViewSomeoneElsesJourney() throws Exception {
        asUser(get("/api/members/{id}/journey", an.getId()), hrToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberId").value(an.getId()))
                .andExpect(jsonPath("$.events.length()").value(1));
    }

    @Test
    void member_cannotViewSomeoneElsesJourney() throws Exception {
        asUser(get("/api/members/{id}/journey", an.getId()), binhToken)
                .andExpect(status().isForbidden());
    }

    @Test
    void unknownMember_returns404_notLoggedIn_returns401() throws Exception {
        asUser(get("/api/members/{id}/journey", 999_999), hrToken)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(MEMBER_NOT_FOUND));
        mockMvc.perform(get("/api/journey/me")).andExpect(status().isUnauthorized());
    }

    private DepartmentMembership stint(Department department, DepartmentPosition position, String start, String end) {
        return DepartmentMembership.builder()
                .member(an)
                .department(department)
                .position(position)
                .startDate(LocalDate.parse(start))
                .endDate(end == null ? null : LocalDate.parse(end))
                .build();
    }

    private ResultActions asUser(MockHttpServletRequestBuilder request, String token) throws Exception {
        return mockMvc.perform(request.header("Authorization", "Bearer " + token));
    }
}
