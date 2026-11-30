package feveid.point;

import feveid.account.enums.AccountRole;
import feveid.member.entity.Member;
import feveid.point.entity.PointTransaction;
import feveid.point.enums.PointTransactionType;
import feveid.point.repository.PointTransactionRepository;
import feveid.shop.entity.Reward;
import feveid.shop.repository.RewardRepository;
import feveid.shop.service.ShopService;
import feveid.support.ApiTestSupport;
import feveid.term.entity.Term;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;

import static feveid.point.service.impl.PointServiceImpl.TERM_NOT_FOUND;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Bảng xếp hạng điểm theo kỳ và trọn đời (requirements.md 11.4, Bài 15.6)
class LeaderboardTest extends ApiTestSupport {

    @Autowired
    private PointTransactionRepository pointTransactionRepository;
    @Autowired
    private RewardRepository rewardRepository;
    @Autowired
    private ShopService shopService;

    private String hrToken;
    private String presidentToken;
    private String memberToken;
    private Term summer;
    private Term fall;
    private Term spring;

    @BeforeEach
    void setUp() throws Exception {
        cleanDatabase();
        createMember("hr@feveid.test", AccountRole.HR, "Le Thi HR");
        createMember("bcn@feveid.test", AccountRole.PRESIDENT, "Pham BCN");
        Member an = createMember("an@feveid.test", AccountRole.MEMBER, "Nguyen Van An");
        Member binh = createMember("binh@feveid.test", AccountRole.MEMBER, "Tran Binh");
        Member chi = createMember("chi@feveid.test", AccountRole.MEMBER, "Le Chi");
        Member dung = createMember("dung@feveid.test", AccountRole.MEMBER, "Vo Dung");
        hrToken = tokenOf("hr@feveid.test");
        presidentToken = tokenOf("bcn@feveid.test");
        memberToken = tokenOf("an@feveid.test");
        spring = createTerm("Spring 2026", "2026-01-01", "2026-04-30");
        summer = createTerm("Summer 2026", "2026-05-01", "2026-08-31");
        fall = createTerm("Fall 2026", "2026-09-01", "2026-12-31");

        // Fall: An 10 (đổi quà 8 điểm, KHÔNG làm giảm điểm xếp hạng), Bình 10, Chi 5, Dũng +3 -3 = 0
        give(an, fall, 10);
        give(binh, fall, 10);
        give(chi, fall, 5);
        give(dung, fall, 3);
        give(dung, fall, -3);
        fall.setShopOpen(true);
        termRepository.save(fall);
        Reward shirt = rewardRepository.save(Reward.builder().term(fall).name("Áo CLB").pointCost(8).quantity(5).build());
        shopService.redeem("an@feveid.test", shirt.getId());
        // Summer: An 20, Chi 100
        give(an, summer, 20);
        give(chi, summer, 100);
    }

    @Test
    void term_earnedPointsOnly_tiesShareRank_zeroExcluded() throws Exception {
        asUser(get("/api/points/leaderboard").param("termId", String.valueOf(fall.getId())), hrToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))   // Dũng tổng 0 -> không có trong bảng
                // An và Bình cùng 10 -> cùng hạng 1, xếp theo tên; Chi hạng 3 (không phải 2)
                .andExpect(jsonPath("$[0].fullName").value("Nguyen Van An"))
                .andExpect(jsonPath("$[0].points").value(10))  // đã đổi quà 8 điểm nhưng vẫn là 10
                .andExpect(jsonPath("$[0].rank").value(1))
                .andExpect(jsonPath("$[1].fullName").value("Tran Binh"))
                .andExpect(jsonPath("$[1].rank").value(1))
                .andExpect(jsonPath("$[2].fullName").value("Le Chi"))
                .andExpect(jsonPath("$[2].points").value(5))
                .andExpect(jsonPath("$[2].rank").value(3));
    }

    @Test
    void lifetime_sumsAllTerms() throws Exception {
        asUser(get("/api/points/leaderboard"), presidentToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].fullName").value("Le Chi"))
                .andExpect(jsonPath("$[0].points").value(105))
                .andExpect(jsonPath("$[0].rank").value(1))
                .andExpect(jsonPath("$[1].fullName").value("Nguyen Van An"))
                .andExpect(jsonPath("$[1].points").value(30))
                .andExpect(jsonPath("$[1].rank").value(2))
                .andExpect(jsonPath("$[2].fullName").value("Tran Binh"))
                .andExpect(jsonPath("$[2].rank").value(3));
    }

    @Test
    void termWithoutPoints_returnsEmptyList() throws Exception {
        asUser(get("/api/points/leaderboard").param("termId", String.valueOf(spring.getId())), hrToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void unknownTerm_returns404() throws Exception {
        asUser(get("/api/points/leaderboard").param("termId", "999999"), hrToken)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(TERM_NOT_FOUND));
    }

    @Test
    void asMember_returns403() throws Exception {
        asUser(get("/api/points/leaderboard"), memberToken)
                .andExpect(status().isForbidden());
    }

    private void give(Member member, Term term, int amount) {
        pointTransactionRepository.save(PointTransaction.builder()
                .member(member)
                .term(term)
                .amount(amount)
                .type(PointTransactionType.ADJUSTMENT)
                .reason("seed")
                .build());
    }

    private Term createTerm(String name, String start, String end) {
        return termRepository.save(Term.builder()
                .name(name)
                .startDate(LocalDate.parse(start))
                .endDate(LocalDate.parse(end))
                .build());
    }

    private ResultActions asUser(MockHttpServletRequestBuilder request, String token) throws Exception {
        return mockMvc.perform(request.header("Authorization", "Bearer " + token));
    }
}
