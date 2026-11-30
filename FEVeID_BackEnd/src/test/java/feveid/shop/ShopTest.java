package feveid.shop;

import feveid.account.enums.AccountRole;
import feveid.member.entity.Member;
import feveid.point.entity.PointTransaction;
import feveid.point.enums.PointTransactionType;
import feveid.point.repository.PointTransactionRepository;
import feveid.shop.entity.Redemption;
import feveid.shop.entity.Reward;
import feveid.shop.enums.RedemptionStatus;
import feveid.shop.repository.RedemptionRepository;
import feveid.shop.repository.RewardRepository;
import feveid.support.ApiTestSupport;
import feveid.term.entity.Term;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Gian hàng nhìn từ phía member (requirements.md 11.3, Bài 15.1)
class ShopTest extends ApiTestSupport {

    @Autowired
    private RewardRepository rewardRepository;
    @Autowired
    private RedemptionRepository redemptionRepository;
    @Autowired
    private PointTransactionRepository pointTransactionRepository;

    private Member an;
    private Member binh;
    private String anToken;
    private Term spring;
    private Term summer;
    private Term fall;

    @BeforeEach
    void setUp() throws Exception {
        cleanDatabase();
        an = createMember("an@feveid.test", AccountRole.MEMBER, "Nguyen Van An");
        binh = createMember("binh@feveid.test", AccountRole.MEMBER, "Tran Binh");
        anToken = tokenOf("an@feveid.test");
        spring = createTerm("Spring 2026", "2026-01-01", "2026-04-30", false);
        summer = createTerm("Summer 2026", "2026-05-01", "2026-08-31", true);
        fall = createTerm("Fall 2026", "2026-09-01", "2026-12-31", true);
    }

    @Test
    void noOpenShop_returnsEmptyList() throws Exception {
        summer.setShopOpen(false);
        fall.setShopOpen(false);
        termRepository.save(summer);
        termRepository.save(fall);

        getAs("/api/shop", anToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void listsOpenShopsNewestFirst_withBalanceOfEachTerm() throws Exception {
        givePoints(an, summer, 7);
        givePoints(an, fall, 12);
        givePoints(an, fall, -2);
        givePoints(an, spring, 50);   // gian hàng Spring đang đóng -> không hiện
        givePoints(binh, fall, 99);   // điểm người khác không lẫn vào

        getAs("/api/shop", anToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].termName").value("Fall 2026"))
                .andExpect(jsonPath("$[0].balance").value(10))
                .andExpect(jsonPath("$[0].rewards.length()").value(0))  // mở rồi nhưng chưa có món nào
                .andExpect(jsonPath("$[1].termName").value("Summer 2026"))
                .andExpect(jsonPath("$[1].balance").value(7));
    }

    @Test
    void hidesHiddenRewards_andShowsRemainingAndMyCount() throws Exception {
        Reward shirt = createReward(fall, "Áo CLB", 10, 5, false);
        createReward(fall, "Món bí mật", 1, 1, true);
        createReward(spring, "Quà gian đóng", 1, 1, false);
        redeem(shirt, an, RedemptionStatus.RESERVED);
        redeem(shirt, an, RedemptionStatus.CANCELLED);  // đã hủy: không tính vào myCount lẫn số đã đổi
        redeem(shirt, binh, RedemptionStatus.DELIVERED);

        getAs("/api/shop", anToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].termName").value("Fall 2026"))
                .andExpect(jsonPath("$[0].rewards.length()").value(1))
                .andExpect(jsonPath("$[0].rewards[0].name").value("Áo CLB"))
                .andExpect(jsonPath("$[0].rewards[0].pointCost").value(10))
                .andExpect(jsonPath("$[0].rewards[0].remaining").value(3))
                .andExpect(jsonPath("$[0].rewards[0].myCount").value(1))
                .andExpect(jsonPath("$[1].rewards.length()").value(0));
    }

    @Test
    void notLoggedIn_returns401() throws Exception {
        mockMvc.perform(get("/api/shop"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- Hỗ trợ ----------

    private ResultActions getAs(String url, String token) throws Exception {
        return mockMvc.perform(get(url)
                .header("Authorization", "Bearer " + token));
    }

    private void givePoints(Member member, Term term, int amount) {
        pointTransactionRepository.save(PointTransaction.builder()
                .member(member)
                .term(term)
                .amount(amount)
                .type(PointTransactionType.ADJUSTMENT)
                .reason("seed")
                .build());
    }

    private Reward createReward(Term term, String name, int pointCost, int quantity, boolean hidden) {
        return rewardRepository.save(Reward.builder()
                .term(term)
                .name(name)
                .pointCost(pointCost)
                .quantity(quantity)
                .hidden(hidden)
                .build());
    }

    private void redeem(Reward reward, Member member, RedemptionStatus status) {
        Instant now = Instant.now();
        redemptionRepository.save(Redemption.builder()
                .reward(reward)
                .member(member)
                .status(status)
                .pointsSpent(reward.getPointCost())
                .deliveredAt(status == RedemptionStatus.DELIVERED ? now : null)
                .cancelledAt(status == RedemptionStatus.CANCELLED ? now : null)
                .build());
    }

    private Term createTerm(String name, String start, String end, boolean shopOpen) {
        return termRepository.save(Term.builder()
                .name(name)
                .startDate(LocalDate.parse(start))
                .endDate(LocalDate.parse(end))
                .shopOpen(shopOpen)
                .build());
    }
}
