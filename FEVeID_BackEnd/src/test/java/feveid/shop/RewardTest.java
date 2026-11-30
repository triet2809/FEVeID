package feveid.shop;

import com.jayway.jsonpath.JsonPath;
import feveid.account.enums.AccountRole;
import feveid.common.upload.ImageStorage;
import feveid.member.entity.Member;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.time.LocalDate;

import static feveid.shop.service.impl.RewardServiceImpl.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Quản lý phần quà (requirements.md 11.4, Bài 15.1)
class RewardTest extends ApiTestSupport {

    @MockitoBean
    private ImageStorage imageStorage;

    @Autowired
    private RewardRepository rewardRepository;
    @Autowired
    private RedemptionRepository redemptionRepository;

    private static final byte[] PNG = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00};

    private Member an;
    private String hrToken;
    private String presidentToken;
    private String anToken;
    private Term fall;
    private Term summer;

    @BeforeEach
    void setUp() throws Exception {
        cleanDatabase();
        createMember("hr@feveid.test", AccountRole.HR, "Le Thi HR");
        createMember("bcn@feveid.test", AccountRole.PRESIDENT, "Tran BCN");
        an = createMember("an@feveid.test", AccountRole.MEMBER, "Nguyen Van An");
        hrToken = tokenOf("hr@feveid.test");
        presidentToken = tokenOf("bcn@feveid.test");
        anToken = tokenOf("an@feveid.test");
        summer = createTerm("Summer 2026", "2026-05-01", "2026-08-31");
        fall = createTerm("Fall 2026", "2026-09-01", "2026-12-31");
    }

    // ---------- Tạo ----------

    @Test
    void create_asHr_returns201WithRemainingEqualQuantity() throws Exception {
        asUser(post("/api/terms/{termId}/rewards", fall.getId()), rewardJson("  Áo CLB  ", 10, 5, 1), hrToken)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.termId").value(fall.getId()))
                .andExpect(jsonPath("$.termName").value("Fall 2026"))
                .andExpect(jsonPath("$.name").value("Áo CLB"))  // đã trim
                .andExpect(jsonPath("$.pointCost").value(10))
                .andExpect(jsonPath("$.quantity").value(5))
                .andExpect(jsonPath("$.limitPerMember").value(1))
                .andExpect(jsonPath("$.hidden").value(false))
                .andExpect(jsonPath("$.redeemedCount").value(0))
                .andExpect(jsonPath("$.remaining").value(5));
    }

    @Test
    void create_asPresident_returns201() throws Exception {
        asUser(post("/api/terms/{termId}/rewards", fall.getId()), rewardJson("Sổ tay", 3, 20, null), presidentToken)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.limitPerMember").doesNotExist());
    }

    @Test
    void create_asMember_returns403() throws Exception {
        asUser(post("/api/terms/{termId}/rewards", fall.getId()), rewardJson("Áo CLB", 10, 5, 1), anToken)
                .andExpect(status().isForbidden());
    }

    @Test
    void create_duplicateNameIgnoringCase_returns409() throws Exception {
        createReward(fall, "Áo CLB", 10, 5);

        asUser(post("/api/terms/{termId}/rewards", fall.getId()), rewardJson("áo clb", 8, 3, null), hrToken)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(NAME_EXISTS));
    }

    @Test
    void create_sameNameInAnotherTerm_returns201() throws Exception {
        createReward(summer, "Áo CLB", 10, 5);

        asUser(post("/api/terms/{termId}/rewards", fall.getId()), rewardJson("Áo CLB", 10, 5, null), hrToken)
                .andExpect(status().isCreated());
    }

    @Test
    void create_invalidValues_returns400() throws Exception {
        // điểm phải > 0
        asUser(post("/api/terms/{termId}/rewards", fall.getId()), rewardJson("Áo CLB", 0, 5, null), hrToken)
                .andExpect(status().isBadRequest());
        // số lượng không âm
        asUser(post("/api/terms/{termId}/rewards", fall.getId()), rewardJson("Áo CLB", 10, -1, null), hrToken)
                .andExpect(status().isBadRequest());
        // giới hạn mỗi người > 0 (không giới hạn thì bỏ trống)
        asUser(post("/api/terms/{termId}/rewards", fall.getId()), rewardJson("Áo CLB", 10, 5, 0), hrToken)
                .andExpect(status().isBadRequest());
        // tên trống
        asUser(post("/api/terms/{termId}/rewards", fall.getId()), rewardJson("   ", 10, 5, null), hrToken)
                .andExpect(status().isBadRequest());
    }

    @Test
    void create_unknownTerm_returns404() throws Exception {
        asUser(post("/api/terms/{termId}/rewards", 999_999), rewardJson("Áo CLB", 10, 5, null), hrToken)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(TERM_NOT_FOUND));
    }

    // ---------- Danh sách ----------

    @Test
    void list_includesHiddenAndCountsOnlyReservedAndDelivered() throws Exception {
        Reward shirt = createReward(fall, "Áo CLB", 10, 5);
        Reward hiddenOne = createReward(fall, "Móc khóa", 2, 10);
        hiddenOne.setHidden(true);
        rewardRepository.save(hiddenOne);
        createReward(summer, "Quà kỳ trước", 1, 1);
        redeem(shirt, RedemptionStatus.RESERVED);
        redeem(shirt, RedemptionStatus.RESERVED);
        redeem(shirt, RedemptionStatus.DELIVERED);
        redeem(shirt, RedemptionStatus.CANCELLED);  // đã hủy thì trả lại món, không tính

        asUser(get("/api/terms/{termId}/rewards", fall.getId()), null, presidentToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))  // không lẫn quà của kỳ khác
                .andExpect(jsonPath("$[0].name").value("Áo CLB"))
                .andExpect(jsonPath("$[0].redeemedCount").value(3))
                .andExpect(jsonPath("$[0].remaining").value(2))
                .andExpect(jsonPath("$[1].name").value("Móc khóa"))
                .andExpect(jsonPath("$[1].hidden").value(true))
                .andExpect(jsonPath("$[1].remaining").value(10));
    }

    @Test
    void list_asMember_returns403() throws Exception {
        asUser(get("/api/terms/{termId}/rewards", fall.getId()), null, anToken)
                .andExpect(status().isForbidden());
    }

    // ---------- Sửa ----------

    @Test
    void update_changesFieldsAndKeepsTerm() throws Exception {
        Reward shirt = createReward(fall, "Áo CLB", 10, 5);

        asUser(put("/api/rewards/{id}", shirt.getId()), rewardJson("Áo CLB 2026", 12, 8, 2), hrToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.termId").value(fall.getId()))
                .andExpect(jsonPath("$.name").value("Áo CLB 2026"))
                .andExpect(jsonPath("$.pointCost").value(12))
                .andExpect(jsonPath("$.quantity").value(8))
                .andExpect(jsonPath("$.limitPerMember").value(2));
    }

    @Test
    void update_quantityBelowRedeemed_returns409() throws Exception {
        Reward shirt = createReward(fall, "Áo CLB", 10, 5);
        redeem(shirt, RedemptionStatus.RESERVED);
        redeem(shirt, RedemptionStatus.DELIVERED);

        asUser(put("/api/rewards/{id}", shirt.getId()), rewardJson("Áo CLB", 10, 1, null), hrToken)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(QUANTITY_BELOW_REDEEMED));
    }

    @Test
    void update_quantityEqualRedeemed_returns200WithZeroRemaining() throws Exception {
        Reward shirt = createReward(fall, "Áo CLB", 10, 5);
        redeem(shirt, RedemptionStatus.RESERVED);
        redeem(shirt, RedemptionStatus.DELIVERED);

        asUser(put("/api/rewards/{id}", shirt.getId()), rewardJson("Áo CLB", 10, 2, null), hrToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.redeemedCount").value(2))
                .andExpect(jsonPath("$.remaining").value(0));
    }

    @Test
    void update_renameToAnotherRewardsName_returns409_butKeepingOwnNameIsFine() throws Exception {
        Reward shirt = createReward(fall, "Áo CLB", 10, 5);
        createReward(fall, "Sổ tay", 3, 20);

        asUser(put("/api/rewards/{id}", shirt.getId()), rewardJson("SỔ TAY", 10, 5, null), hrToken)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(NAME_EXISTS));
        asUser(put("/api/rewards/{id}", shirt.getId()), rewardJson("Áo CLB", 11, 5, null), hrToken)
                .andExpect(status().isOk());
    }

    @Test
    void update_unknownReward_returns404() throws Exception {
        asUser(put("/api/rewards/{id}", 999_999), rewardJson("Áo CLB", 10, 5, null), hrToken)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(REWARD_NOT_FOUND));
    }

    // ---------- Ẩn / hiện ----------

    @Test
    void visibility_hideThenShow() throws Exception {
        Reward shirt = createReward(fall, "Áo CLB", 10, 5);

        asUser(patch("/api/rewards/{id}/visibility", shirt.getId()), "{\"hidden\": true}", hrToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hidden").value(true));
        asUser(patch("/api/rewards/{id}/visibility", shirt.getId()), "{\"hidden\": false}", hrToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hidden").value(false));
    }

    @Test
    void visibility_missingField_returns400() throws Exception {
        Reward shirt = createReward(fall, "Áo CLB", 10, 5);

        asUser(patch("/api/rewards/{id}/visibility", shirt.getId()), "{}", hrToken)
                .andExpect(status().isBadRequest());
    }

    // ---------- Ảnh ----------

    @Test
    void uploadImage_savesUrlWithFixedPublicId() throws Exception {
        Reward shirt = createReward(fall, "Áo CLB", 10, 5);
        String publicId = "feveid/rewards/" + shirt.getId() + "/image";
        String url = "https://res.cloudinary.com/demo/image/upload/v1/" + publicId + ".png";
        when(imageStorage.upload(any(), eq(publicId))).thenReturn(url);

        String body = mockMvc.perform(multipart(HttpMethod.PUT, "/api/rewards/{id}/image", shirt.getId())
                        .file(new MockMultipartFile("file", "ao.png", MediaType.IMAGE_PNG_VALUE, PNG))
                        .header("Authorization", "Bearer " + hrToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(JsonPath.<String>read(body, "$.imageUrl")).isEqualTo(url);
        verify(imageStorage).upload(any(), eq(publicId));
    }

    @Test
    void deleteImage_removesUrl() throws Exception {
        Reward shirt = createReward(fall, "Áo CLB", 10, 5);
        shirt.setImageUrl("https://res.cloudinary.com/demo/image/upload/v1/x.png");
        rewardRepository.save(shirt);

        asUser(delete("/api/rewards/{id}/image", shirt.getId()), null, hrToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imageUrl").doesNotExist());
        verify(imageStorage).delete("feveid/rewards/" + shirt.getId() + "/image");
    }

    // ---------- Ràng buộc DB của sổ cái (V15) ----------

    @Test
    void ledger_redeemWithoutRedemption_isRejectedByDatabase() {
        assertThatThrownBy(() -> jdbcTemplate.update("""
                INSERT INTO point_transactions (member_id, term_id, amount, type) VALUES (?, ?, -10, 'REDEEM')
                """, an.getId(), fall.getId()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void ledger_secondRefundForSameRedemption_isRejectedByDatabase() {
        Redemption redemption = redeem(createReward(fall, "Áo CLB", 10, 5), RedemptionStatus.CANCELLED);
        String insert = """
                INSERT INTO point_transactions (member_id, term_id, amount, type, redemption_id)
                VALUES (?, ?, ?, ?, ?)
                """;
        jdbcTemplate.update(insert, an.getId(), fall.getId(), 10, "REFUND", redemption.getId());

        assertThatThrownBy(() -> jdbcTemplate.update(insert, an.getId(), fall.getId(), 10, "REFUND",
                redemption.getId()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    // ---------- Hỗ trợ ----------

    private Reward createReward(Term term, String name, int pointCost, int quantity) {
        return rewardRepository.save(Reward.builder()
                .term(term)
                .name(name)
                .pointCost(pointCost)
                .quantity(quantity)
                .build());
    }

    // Tạo thẳng lượt đổi trong DB (API đổi quà làm ở Bài 15.3)
    private Redemption redeem(Reward reward, RedemptionStatus status) {
        Instant now = Instant.now();
        return redemptionRepository.save(Redemption.builder()
                .reward(reward)
                .member(an)
                .status(status)
                .pointsSpent(reward.getPointCost())
                .deliveredAt(status == RedemptionStatus.DELIVERED ? now : null)
                .cancelledAt(status == RedemptionStatus.CANCELLED ? now : null)
                .build());
    }

    private Term createTerm(String name, String start, String end) {
        return termRepository.save(Term.builder()
                .name(name)
                .startDate(LocalDate.parse(start))
                .endDate(LocalDate.parse(end))
                .build());
    }

    private static String rewardJson(String name, int pointCost, int quantity, Integer limitPerMember) {
        return """
                {"name": "%s", "description": "Quà tổng kết", "pointCost": %d, "quantity": %d, "limitPerMember": %s}
                """.formatted(name, pointCost, quantity, limitPerMember);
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
