package feveid.shop;

import feveid.account.enums.AccountRole;
import feveid.common.exception.ConflictException;
import feveid.member.entity.Member;
import feveid.point.entity.PointTransaction;
import feveid.point.enums.PointTransactionType;
import feveid.point.repository.PointTransactionRepository;
import feveid.shop.entity.Redemption;
import feveid.shop.entity.Reward;
import feveid.shop.enums.RedemptionStatus;
import feveid.shop.repository.RedemptionRepository;
import feveid.shop.repository.RewardRepository;
import feveid.shop.service.RedemptionManagementService;
import feveid.shop.service.ShopService;
import feveid.support.ApiTestSupport;
import feveid.term.entity.Term;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static feveid.shop.service.impl.RedemptionManagementServiceImpl.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// HR/BCN: danh sách đăng ký nhận quà, trao quà, xuất CSV (requirements.md 11.4, Bài 15.4)
class RedemptionManagementTest extends ApiTestSupport {

    @Autowired
    private RewardRepository rewardRepository;
    @Autowired
    private RedemptionRepository redemptionRepository;
    @Autowired
    private PointTransactionRepository pointTransactionRepository;
    @Autowired
    private ShopService shopService;
    @Autowired
    private RedemptionManagementService redemptionManagementService;

    private Member an;
    private Member binh;
    private String anToken;
    private String hrToken;
    private String presidentToken;
    private Term summer;
    private Term fall;
    private Reward shirt;
    private Reward notebook;

    @BeforeEach
    void setUp() throws Exception {
        cleanDatabase();
        an = createMember("an@feveid.test", AccountRole.MEMBER, "Nguyen Van An");
        binh = createMember("binh@feveid.test", AccountRole.MEMBER, "Tran Binh");
        createMember("hr@feveid.test", AccountRole.HR, "Le Thi HR");
        createMember("bcn@feveid.test", AccountRole.PRESIDENT, "Pham BCN");
        anToken = tokenOf("an@feveid.test");
        hrToken = tokenOf("hr@feveid.test");
        presidentToken = tokenOf("bcn@feveid.test");
        summer = createTerm("Summer 2026", "2026-05-01", "2026-08-31");
        fall = createTerm("Fall 2026", "2026-09-01", "2026-12-31");
        shirt = createReward(fall, "Áo CLB", 10);
        notebook = createReward(fall, "Sổ tay", 3);
        givePoints(an, fall, 50);
        givePoints(binh, fall, 50);
        givePoints(an, summer, 50);
    }

    // ---------- Danh sách ----------

    @Test
    void list_groupedByRewardThenMemberName_allStatuses() throws Exception {
        long binhNotebook = redeem("binh@feveid.test", notebook);
        redeem("binh@feveid.test", shirt);
        long anShirt = redeem("an@feveid.test", shirt);
        shopService.cancel("binh@feveid.test", binhNotebook);

        asUser(get("/api/terms/{termId}/redemptions", fall.getId()), presidentToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                // Áo CLB (tạo trước) trước Sổ tay; trong Áo CLB: "Nguyen Van An" trước "Tran Binh"
                .andExpect(jsonPath("$[0].id").value(anShirt))
                .andExpect(jsonPath("$[0].memberName").value("Nguyen Van An"))
                .andExpect(jsonPath("$[0].rewardName").value("Áo CLB"))
                .andExpect(jsonPath("$[1].memberName").value("Tran Binh"))
                .andExpect(jsonPath("$[1].rewardName").value("Áo CLB"))
                .andExpect(jsonPath("$[2].rewardName").value("Sổ tay"))
                .andExpect(jsonPath("$[2].status").value("CANCELLED"));
    }

    @Test
    void list_filterByStatus_andOtherTermsExcluded() throws Exception {
        redeem("an@feveid.test", shirt);
        long binhShirt = redeem("binh@feveid.test", shirt);
        redeem("an@feveid.test", createReward(summer, "Mũ Summer", 5));  // kỳ khác
        redemptionManagementService.deliver("hr@feveid.test", binhShirt);

        asUser(get("/api/terms/{termId}/redemptions", fall.getId()).param("status", "DELIVERED"), hrToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].memberName").value("Tran Binh"));
        asUser(get("/api/terms/{termId}/redemptions", fall.getId()), hrToken)
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void list_asMember_returns403_unknownTerm_returns404() throws Exception {
        asUser(get("/api/terms/{termId}/redemptions", fall.getId()), anToken)
                .andExpect(status().isForbidden());
        asUser(get("/api/terms/{termId}/redemptions", 999_999), hrToken)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(TERM_NOT_FOUND));
    }

    // ---------- Trao quà ----------

    @Test
    void deliver_marksDeliveredAndRecordsWho_evenAfterShopClosed_pointsUnchanged() throws Exception {
        long id = redeem("an@feveid.test", shirt);
        fall.setShopOpen(false);  // buổi tổng kết: gian hàng đã đóng
        termRepository.save(fall);

        asUser(post("/api/redemptions/{id}/deliver", id), hrToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"))
                .andExpect(jsonPath("$.deliveredAt").exists())
                .andExpect(jsonPath("$.deliveredByName").value("Le Thi HR"));

        assertThat(balance(an, fall)).isEqualTo(40);  // trao quà không đụng tới điểm
        // Member thấy trạng thái mới trong "quà của tôi"
        asUser(get("/api/redemptions/me"), anToken)
                .andExpect(jsonPath("$[0].status").value("DELIVERED"))
                .andExpect(jsonPath("$[0].deliveredByName").value("Le Thi HR"));
    }

    @Test
    void deliver_twice_orCancelled_returns409() throws Exception {
        long delivered = redeem("an@feveid.test", shirt);
        long cancelled = redeem("binh@feveid.test", shirt);
        redemptionManagementService.deliver("hr@feveid.test", delivered);
        shopService.cancel("binh@feveid.test", cancelled);

        asUser(post("/api/redemptions/{id}/deliver", delivered), hrToken)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(DELIVER_NOT_RESERVED));
        asUser(post("/api/redemptions/{id}/deliver", cancelled), presidentToken)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(DELIVER_NOT_RESERVED));
    }

    @Test
    void deliver_asMember_returns403_unknown_returns404() throws Exception {
        long id = redeem("an@feveid.test", shirt);

        asUser(post("/api/redemptions/{id}/deliver", id), anToken)
                .andExpect(status().isForbidden());
        asUser(post("/api/redemptions/{id}/deliver", 999_999), hrToken)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(REDEMPTION_NOT_FOUND));
    }

    @Test
    void cancel_afterDelivered_returns409_forMemberAndHr() throws Exception {
        long id = redeem("an@feveid.test", shirt);
        redemptionManagementService.deliver("hr@feveid.test", id);

        asUser(post("/api/redemptions/{id}/cancel", id), anToken).andExpect(status().isConflict());
        asUser(post("/api/redemptions/{id}/cancel", id), hrToken).andExpect(status().isConflict());
        assertThat(balance(an, fall)).isEqualTo(40);  // đã nhận quà thì không được hoàn điểm
    }

    @Test
    void race_deliverVsCancel_exactlyOneWins_andStateMatchesLedger() throws Exception {
        long id = redeem("an@feveid.test", shirt);

        List<Boolean> results = race(List.of(
                () -> redemptionManagementService.deliver("hr@feveid.test", id),
                () -> shopService.cancel("an@feveid.test", id)));

        assertThat(results).filteredOn(ok -> ok).hasSize(1);
        Redemption after = redemptionRepository.findById(id).orElseThrow();
        long refunds = refunds(an);
        if (after.getStatus() == RedemptionStatus.DELIVERED) {
            assertThat(refunds).isZero();   // đã trao thì không hoàn
            assertThat(balance(an, fall)).isEqualTo(40);
        } else {
            assertThat(after.getStatus()).isEqualTo(RedemptionStatus.CANCELLED);
            assertThat(refunds).isEqualTo(1);
            assertThat(balance(an, fall)).isEqualTo(50);
        }
    }

    // ---------- Xuất CSV ----------

    @Test
    void export_csvForExcel_activeOnly() throws Exception {
        long binhNotebook = redeem("binh@feveid.test", notebook);
        long binhShirt = redeem("binh@feveid.test", shirt);
        redeem("an@feveid.test", shirt);
        redemptionManagementService.deliver("hr@feveid.test", binhShirt);
        shopService.cancel("binh@feveid.test", binhNotebook);  // đã hủy -> không có trong file

        MockHttpServletResponse response = asUser(get("/api/terms/{termId}/redemptions/export", fall.getId()), hrToken)
                .andExpect(status().isOk())
                .andReturn().getResponse();

        assertThat(response.getContentType()).startsWith("text/csv");
        assertThat(response.getHeader(HttpHeaders.CONTENT_DISPOSITION))
                .isEqualTo("attachment; filename=\"doi-qua-fall-2026.csv\"");
        String csv = new String(response.getContentAsByteArray(), StandardCharsets.UTF_8);
        assertThat(csv).startsWith("﻿" + CSV_HEADER + "\r\n");  // BOM cho Excel
        List<String> rows = csv.lines().skip(1).toList();
        assertThat(rows).hasSize(2);
        assertThat(rows.get(0)).startsWith("\"Áo CLB\",\"Nguyen Van An\",\"\",\"an@feveid.test\",\"10\",\"Chờ nhận\",");
        assertThat(rows.get(1)).startsWith("\"Áo CLB\",\"Tran Binh\",\"\",\"binh@feveid.test\",\"10\",\"Đã trao\",");
    }

    @Test
    void export_escapesQuotesAndCommas_andNeutralizesFormulas() throws Exception {
        an.setFullName("=HYPERLINK(\"http://evil.test\",\"Bấm\")");
        memberRepository.save(an);
        binh.setFullName("Lê, \"Tí\"");
        memberRepository.save(binh);
        redeem("an@feveid.test", shirt);
        redeem("binh@feveid.test", shirt);

        String csv = new String(asUser(get("/api/terms/{termId}/redemptions/export", fall.getId()), hrToken)
                .andReturn().getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);

        // Dấu " nhân đôi, dấu phẩy nằm gọn trong "...": không lệch cột
        assertThat(csv).contains("\"Lê, \"\"Tí\"\"\"");
        // Ô bắt đầu bằng = có thêm ' phía trước: Excel hiện là chữ, không chạy công thức
        assertThat(csv).contains("\"'=HYPERLINK(\"\"http://evil.test\"\",\"\"Bấm\"\")\"");
    }

    @Test
    void export_asMember_returns403_unknownTerm_returnsJson404() throws Exception {
        asUser(get("/api/terms/{termId}/redemptions/export", fall.getId()), anToken)
                .andExpect(status().isForbidden());
        asUser(get("/api/terms/{termId}/redemptions/export", 999_999), hrToken)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(TERM_NOT_FOUND));
    }

    // ---------- Hỗ trợ ----------

    private long redeem(String email, Reward reward) {
        return shopService.redeem(email, reward.getId()).id();
    }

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

    private long refunds(Member member) {
        return pointTransactionRepository.findByMemberIdOrderByCreatedAtDescIdDesc(member.getId()).stream()
                .filter(t -> t.getType() == PointTransactionType.REFUND)
                .count();
    }

    private Reward createReward(Term term, String name, int pointCost) {
        return rewardRepository.save(Reward.builder()
                .term(term)
                .name(name)
                .pointCost(pointCost)
                .quantity(10)
                .build());
    }

    private Term createTerm(String name, String start, String end) {
        return termRepository.save(Term.builder()
                .name(name)
                .startDate(LocalDate.parse(start))
                .endDate(LocalDate.parse(end))
                .shopOpen(true)
                .build());
    }

    private ResultActions asUser(MockHttpServletRequestBuilder request, String token) throws Exception {
        return mockMvc.perform(request.header("Authorization", "Bearer " + token));
    }
}
