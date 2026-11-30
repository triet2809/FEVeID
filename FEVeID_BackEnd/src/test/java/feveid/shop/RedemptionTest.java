package feveid.shop;

import com.jayway.jsonpath.JsonPath;
import feveid.account.enums.AccountRole;
import feveid.common.exception.ConflictException;
import feveid.member.entity.Member;
import feveid.point.entity.PointTransaction;
import feveid.point.enums.PointTransactionType;
import feveid.point.repository.PointTransactionRepository;
import feveid.shop.entity.Reward;
import feveid.shop.enums.RedemptionStatus;
import feveid.shop.repository.RedemptionRepository;
import feveid.shop.repository.RewardRepository;
import feveid.shop.service.ShopService;
import feveid.support.ApiTestSupport;
import feveid.term.entity.Term;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static feveid.shop.service.impl.ShopServiceImpl.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Đổi quà + hủy (requirements.md 11.3, 11.5, Bài 15.3). Kỳ Fall và Summer đang mở gian hàng, Spring đóng
class RedemptionTest extends ApiTestSupport {

    @Autowired
    private RewardRepository rewardRepository;
    @Autowired
    private RedemptionRepository redemptionRepository;
    @Autowired
    private PointTransactionRepository pointTransactionRepository;
    // Gọi thẳng service cho test nhiều luồng
    @Autowired
    private ShopService shopService;

    private Member an;
    private Member binh;
    private String anToken;
    private String binhToken;
    private String hrToken;
    private Term spring;
    private Term summer;
    private Term fall;

    @BeforeEach
    void setUp() throws Exception {
        cleanDatabase();
        an = createMember("an@feveid.test", AccountRole.MEMBER, "Nguyen Van An");
        binh = createMember("binh@feveid.test", AccountRole.MEMBER, "Tran Binh");
        createMember("hr@feveid.test", AccountRole.HR, "Le Thi HR");
        anToken = tokenOf("an@feveid.test");
        binhToken = tokenOf("binh@feveid.test");
        hrToken = tokenOf("hr@feveid.test");
        spring = createTerm("Spring 2026", "2026-01-01", "2026-04-30", false);
        summer = createTerm("Summer 2026", "2026-05-01", "2026-08-31", true);
        fall = createTerm("Fall 2026", "2026-09-01", "2026-12-31", true);
    }

    // ---------- Đổi quà ----------

    @Test
    void redeem_success_deductsPointsAndReservesOneItem() throws Exception {
        givePoints(an, fall, 15);
        Reward shirt = createReward(fall, "Áo CLB", 10, 5, null);

        String body = redeem(shirt, anToken)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rewardId").value(shirt.getId()))
                .andExpect(jsonPath("$.rewardName").value("Áo CLB"))
                .andExpect(jsonPath("$.termName").value("Fall 2026"))
                .andExpect(jsonPath("$.pointsSpent").value(10))
                .andExpect(jsonPath("$.status").value("RESERVED"))
                .andReturn().getResponse().getContentAsString();
        long redemptionId = ((Number) JsonPath.read(body, "$.id")).longValue();

        assertThat(balance(an, fall)).isEqualTo(5);
        // Sổ cái có đúng 1 dòng REDEEM -10, gắn với lượt đổi vừa tạo
        List<PointTransaction> redeems = ledger(an, PointTransactionType.REDEEM);
        assertThat(redeems).hasSize(1);
        assertThat(redeems.getFirst().getAmount()).isEqualTo(-10);
        assertThat(redeems.getFirst().getRedemption().getId()).isEqualTo(redemptionId);

        asUser(get("/api/shop"), null, anToken)
                .andExpect(jsonPath("$[0].termName").value("Fall 2026"))
                .andExpect(jsonPath("$[0].balance").value(5))
                .andExpect(jsonPath("$[0].rewards[0].remaining").value(4))
                .andExpect(jsonPath("$[0].rewards[0].myCount").value(1));
        // Lịch sử điểm ghi rõ đổi quà gì
        asUser(get("/api/points/me"), null, anToken)
                .andExpect(jsonPath("$.history[0].type").value("REDEEM"))
                .andExpect(jsonPath("$.history[0].rewardName").value("Áo CLB"));
    }

    @Test
    void redeem_exactBalance_succeedsAndLeavesZero() throws Exception {
        givePoints(an, fall, 10);
        Reward shirt = createReward(fall, "Áo CLB", 10, 5, null);

        redeem(shirt, anToken).andExpect(status().isCreated());

        assertThat(balance(an, fall)).isZero();
    }

    @Test
    void redeem_notEnoughPoints_returns409AndChangesNothing() throws Exception {
        givePoints(an, fall, 9);
        Reward shirt = createReward(fall, "Áo CLB", 10, 5, null);

        redeem(shirt, anToken)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(NOT_ENOUGH_POINTS));

        assertThat(balance(an, fall)).isEqualTo(9);
        assertThat(redemptionRepository.count()).isZero();
    }

    @Test
    void redeem_usesPointsOfTheRewardsTerm_notOtherTerms() throws Exception {
        givePoints(an, summer, 50);  // điểm Summer không dùng cho quà Fall
        Reward fallShirt = createReward(fall, "Áo Fall", 10, 5, null);
        Reward summerHat = createReward(summer, "Mũ Summer", 10, 5, null);

        redeem(fallShirt, anToken)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(NOT_ENOUGH_POINTS));
        redeem(summerHat, anToken)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.termName").value("Summer 2026"));

        assertThat(balance(an, summer)).isEqualTo(40);
    }

    @Test
    void redeem_shopClosed_returns409() throws Exception {
        givePoints(an, spring, 50);
        Reward old = createReward(spring, "Quà Spring", 10, 5, null);

        redeem(old, anToken)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(SHOP_CLOSED));
    }

    @Test
    void redeem_soldOut_returns409() throws Exception {
        givePoints(an, fall, 50);
        givePoints(binh, fall, 50);
        Reward last = createReward(fall, "Món cuối", 10, 1, null);
        redeem(last, binhToken).andExpect(status().isCreated());

        redeem(last, anToken)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(SOLD_OUT));
    }

    @Test
    void redeem_limitPerMemberReached_returns409() throws Exception {
        givePoints(an, fall, 50);
        Reward shirt = createReward(fall, "Áo CLB", 10, 5, 2);
        redeem(shirt, anToken).andExpect(status().isCreated());
        redeem(shirt, anToken).andExpect(status().isCreated());

        redeem(shirt, anToken)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(LIMIT_REACHED));
        assertThat(balance(an, fall)).isEqualTo(30);
    }

    @Test
    void redeem_cancelledRedemption_freesStockAndLimit() throws Exception {
        givePoints(an, fall, 50);
        Reward last = createReward(fall, "Món cuối", 10, 1, 1);
        long id = redeemAndGetId(last, anToken);
        cancel(id, anToken).andExpect(status().isOk());

        // Đã hủy thì món được trả lại kho và không tính vào giới hạn của tôi
        redeem(last, anToken).andExpect(status().isCreated());
    }

    @Test
    void redeem_hiddenOrUnknownReward_returns404() throws Exception {
        givePoints(an, fall, 50);
        Reward secret = createReward(fall, "Món ẩn", 10, 5, null);
        secret.setHidden(true);
        rewardRepository.save(secret);

        redeem(secret, anToken)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(REWARD_NOT_FOUND));
        asUser(post("/api/rewards/{id}/redemptions", 999_999), null, anToken)
                .andExpect(status().isNotFound());
    }

    @Test
    void redeem_notLoggedIn_returns401() throws Exception {
        Reward shirt = createReward(fall, "Áo CLB", 10, 5, null);

        mockMvc.perform(post("/api/rewards/{id}/redemptions", shirt.getId()))
                .andExpect(status().isUnauthorized());
    }

    // ---------- Hủy ----------

    @Test
    void cancel_own_refundsPointsAndReturnsItem() throws Exception {
        givePoints(an, fall, 15);
        Reward shirt = createReward(fall, "Áo CLB", 10, 5, null);
        long id = redeemAndGetId(shirt, anToken);

        cancel(id, anToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelledAt").exists())
                .andExpect(jsonPath("$.cancelledByName").doesNotExist());  // tự hủy

        assertThat(balance(an, fall)).isEqualTo(15);
        List<PointTransaction> refunds = ledger(an, PointTransactionType.REFUND);
        assertThat(refunds).hasSize(1);
        assertThat(refunds.getFirst().getAmount()).isEqualTo(10);
        assertThat(refunds.getFirst().getRedemption().getId()).isEqualTo(id);
        asUser(get("/api/shop"), null, anToken)
                .andExpect(jsonPath("$[0].rewards[0].remaining").value(5))
                .andExpect(jsonPath("$[0].rewards[0].myCount").value(0));
    }

    @Test
    void cancel_refundsPointsSpent_evenIfPriceChangedAfterwards() throws Exception {
        givePoints(an, fall, 10);
        Reward shirt = createReward(fall, "Áo CLB", 10, 5, null);
        long id = redeemAndGetId(shirt, anToken);
        shirt.setPointCost(25);  // HR tăng giá sau khi An đã đổi
        rewardRepository.save(shirt);

        cancel(id, anToken).andExpect(status().isOk());

        assertThat(balance(an, fall)).isEqualTo(10);  // hoàn 10 đã trừ, không phải 25
    }

    @Test
    void cancel_someoneElsesRedemption_asMember_returns404() throws Exception {
        givePoints(an, fall, 10);
        long id = redeemAndGetId(createReward(fall, "Áo CLB", 10, 5, null), anToken);

        cancel(id, binhToken)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(REDEMPTION_NOT_FOUND));
        assertThat(balance(an, fall)).isZero();
    }

    @Test
    void cancel_twice_returns409AndRefundsOnce() throws Exception {
        givePoints(an, fall, 10);
        long id = redeemAndGetId(createReward(fall, "Áo CLB", 10, 5, null), anToken);
        cancel(id, anToken).andExpect(status().isOk());

        cancel(id, anToken)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(NOT_RESERVED));
        assertThat(balance(an, fall)).isEqualTo(10);
    }

    @Test
    void cancel_delivered_returns409() throws Exception {
        givePoints(an, fall, 10);
        long id = redeemAndGetId(createReward(fall, "Áo CLB", 10, 5, null), anToken);
        // API trao quà làm ở 15.4: tạm đổi thẳng trong DB
        jdbcTemplate.update("UPDATE redemptions SET status = 'DELIVERED', delivered_at = now() WHERE id = ?", id);

        cancel(id, anToken)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(NOT_RESERVED));
    }

    @Test
    void cancel_asMember_afterShopClosed_returns409() throws Exception {
        givePoints(an, fall, 10);
        long id = redeemAndGetId(createReward(fall, "Áo CLB", 10, 5, null), anToken);
        closeShop(fall);

        cancel(id, anToken)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(SHOP_CLOSED));
    }

    @Test
    void cancel_asHr_afterShopClosed_refundsAndRecordsWhoCancelled() throws Exception {
        givePoints(an, fall, 10);
        long id = redeemAndGetId(createReward(fall, "Áo CLB", 10, 5, null), anToken);
        closeShop(fall);

        cancel(id, hrToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelledByName").value("Le Thi HR"));
        assertThat(balance(an, fall)).isEqualTo(10);  // hoàn cho An, không phải cho HR
    }

    // ---------- Quà của tôi ----------

    @Test
    void myRedemptions_newestFirst_onlyMine() throws Exception {
        givePoints(an, fall, 50);
        givePoints(binh, fall, 50);
        Reward shirt = createReward(fall, "Áo CLB", 10, 5, null);
        Reward notebook = createReward(fall, "Sổ tay", 3, 5, null);
        long first = redeemAndGetId(shirt, anToken);
        redeem(notebook, anToken).andExpect(status().isCreated());
        redeem(shirt, binhToken).andExpect(status().isCreated());
        cancel(first, anToken).andExpect(status().isOk());

        asUser(get("/api/redemptions/me"), null, anToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].rewardName").value("Sổ tay"))
                .andExpect(jsonPath("$[0].status").value("RESERVED"))
                .andExpect(jsonPath("$[1].rewardName").value("Áo CLB"))
                .andExpect(jsonPath("$[1].status").value("CANCELLED"));
    }

    // ---------- Đồng thời (requirements 11.5: "kể cả khi nhiều người đổi cùng lúc") ----------

    @Test
    void race_samePersonTwoDifferentRewards_neverGoesNegative() throws Exception {
        // 10 điểm, 2 món 10 điểm: khóa reward KHÔNG đủ (2 món = 2 dòng khác nhau), phải khóa member
        givePoints(an, fall, 10);
        Reward shirt = createReward(fall, "Áo CLB", 10, 5, null);
        Reward hat = createReward(fall, "Mũ CLB", 10, 5, null);

        List<Boolean> results = race(List.of(
                () -> shopService.redeem("an@feveid.test", shirt.getId()),
                () -> shopService.redeem("an@feveid.test", hat.getId())));

        assertThat(results).filteredOn(ok -> ok).hasSize(1);
        assertThat(balance(an, fall)).isZero();
    }

    @Test
    void race_twoPeopleForTheLastItem_onlyOneGetsIt() throws Exception {
        givePoints(an, fall, 10);
        givePoints(binh, fall, 10);
        Reward last = createReward(fall, "Món cuối", 10, 1, null);

        List<Boolean> results = race(List.of(
                () -> shopService.redeem("an@feveid.test", last.getId()),
                () -> shopService.redeem("binh@feveid.test", last.getId())));

        assertThat(results).filteredOn(ok -> ok).hasSize(1);
        assertThat(redemptionRepository.countByRewardIdAndStatusIn(last.getId(), RedemptionStatus.ACTIVE))
                .isEqualTo(1);
    }

    @Test
    void race_doubleClickWithLimitOne_onlyOneRedemption() throws Exception {
        givePoints(an, fall, 100);
        Reward shirt = createReward(fall, "Áo CLB", 10, 10, 1);

        List<Boolean> results = race(List.of(
                () -> shopService.redeem("an@feveid.test", shirt.getId()),
                () -> shopService.redeem("an@feveid.test", shirt.getId()),
                () -> shopService.redeem("an@feveid.test", shirt.getId())));

        assertThat(results).filteredOn(ok -> ok).hasSize(1);
        assertThat(balance(an, fall)).isEqualTo(90);
    }

    @Test
    void race_cancelTwiceAtOnce_refundsOnlyOnce() throws Exception {
        givePoints(an, fall, 10);
        long id = redeemAndGetId(createReward(fall, "Áo CLB", 10, 5, null), anToken);

        List<Boolean> results = race(List.of(
                () -> shopService.cancel("an@feveid.test", id),
                () -> shopService.cancel("an@feveid.test", id)));

        assertThat(results).filteredOn(ok -> ok).hasSize(1);
        assertThat(ledger(an, PointTransactionType.REFUND)).hasSize(1);
        assertThat(balance(an, fall)).isEqualTo(10);
    }

    // ---------- Hỗ trợ ----------

    // Chạy các việc cùng lúc (súng lệnh CountDownLatch như PointTest). true = thành công, false = bị 409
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

    private ResultActions redeem(Reward reward, String token) throws Exception {
        return asUser(post("/api/rewards/{id}/redemptions", reward.getId()), null, token);
    }

    private long redeemAndGetId(Reward reward, String token) throws Exception {
        String body = redeem(reward, token)
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private ResultActions cancel(long redemptionId, String token) throws Exception {
        return asUser(post("/api/redemptions/{id}/cancel", redemptionId), null, token);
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

    private long balance(Member member, Term term) {
        return pointTransactionRepository.balanceOf(member.getId(), term.getId());
    }

    private List<PointTransaction> ledger(Member member, PointTransactionType type) {
        return pointTransactionRepository.findByMemberIdOrderByCreatedAtDescIdDesc(member.getId()).stream()
                .filter(t -> t.getType() == type)
                .toList();
    }

    private Reward createReward(Term term, String name, int pointCost, int quantity, Integer limitPerMember) {
        return rewardRepository.save(Reward.builder()
                .term(term)
                .name(name)
                .pointCost(pointCost)
                .quantity(quantity)
                .limitPerMember(limitPerMember)
                .build());
    }

    private void closeShop(Term term) {
        term.setShopOpen(false);
        termRepository.save(term);
    }

    private Term createTerm(String name, String start, String end, boolean shopOpen) {
        return termRepository.save(Term.builder()
                .name(name)
                .startDate(LocalDate.parse(start))
                .endDate(LocalDate.parse(end))
                .shopOpen(shopOpen)
                .build());
    }

    private ResultActions asUser(MockHttpServletRequestBuilder request, String json, String token)
            throws Exception {
        request.header("Authorization", "Bearer " + token);
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mockMvc.perform(request);
    }
}
