package feveid.shop.service.impl;

import feveid.common.exception.ConflictException;
import feveid.common.exception.NotFoundException;
import feveid.common.upload.ImageStorage;
import feveid.common.upload.ImageValidator;
import feveid.shop.dto.RewardRequest;
import feveid.shop.dto.RewardResponse;
import feveid.shop.entity.Reward;
import feveid.shop.enums.RedemptionStatus;
import feveid.shop.repository.RedemptionRepository;
import feveid.shop.repository.RewardRepository;
import feveid.shop.service.RewardService;
import feveid.term.entity.Term;
import feveid.term.repository.TermRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RewardServiceImpl implements RewardService {

    // Thông báo lỗi dùng chung với test (RewardTest)
    public static final String REWARD_NOT_FOUND = "Không tìm thấy phần quà";
    public static final String TERM_NOT_FOUND = "Không tìm thấy kỳ";
    public static final String NAME_EXISTS = "Gian hàng của kỳ này đã có phần quà cùng tên";
    public static final String QUANTITY_BELOW_REDEEMED = "Số lượng không được nhỏ hơn số đã có người đổi";

    private final RewardRepository rewardRepository;
    private final RedemptionRepository redemptionRepository;
    private final TermRepository termRepository;
    private final ImageStorage imageStorage;

    @Override
    @Transactional(readOnly = true)
    public List<RewardResponse> getRewards(Long termId) {
        if (!termRepository.existsById(termId)) {
            throw new NotFoundException(TERM_NOT_FOUND);
        }
        List<Reward> rewards = rewardRepository.findByTermIdOrderByIdAsc(termId);
        // 1 câu đếm cho cả danh sách thay vì mỗi món 1 câu
        Map<Long, Long> redeemed = redeemedCounts(rewards);
        return rewards.stream()
                .map(r -> RewardResponse.from(r, redeemed.getOrDefault(r.getId(), 0L)))
                .toList();
    }

    @Override
    @Transactional
    public RewardResponse createReward(Long termId, RewardRequest request) {
        Term term = termRepository.findById(termId)
                .orElseThrow(() -> new NotFoundException(TERM_NOT_FOUND));
        // Kiểm tra trước để trả 409 dễ hiểu; unique index uq_rewards_term_name là lưới an toàn cuối
        if (rewardRepository.existsByTermIdAndNameIgnoreCase(termId, request.name())) {
            throw new ConflictException(NAME_EXISTS);
        }
        Reward reward = Reward.builder().term(term).build();
        apply(reward, request);
        return RewardResponse.from(rewardRepository.save(reward), 0);
    }

    @Override
    @Transactional
    public RewardResponse updateReward(Long id, RewardRequest request) {
        // Khóa dòng reward: nếu không, HR giảm số lượng đúng lúc member đang đổi món này thì có thể
        // cả hai cùng thấy số đã đổi cũ -> số đã đổi vượt quantity. Cùng ổ khóa với lúc đổi quà (Bài 15.3)
        Reward reward = rewardRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException(REWARD_NOT_FOUND));
        Long termId = reward.getTerm().getId();
        if (rewardRepository.existsByTermIdAndNameIgnoreCaseAndIdNot(termId, request.name(), id)) {
            throw new ConflictException(NAME_EXISTS);
        }
        long redeemed = redemptionRepository.countByRewardIdAndStatusIn(id, RedemptionStatus.ACTIVE);
        if (request.quantity() < redeemed) {
            throw new ConflictException(QUANTITY_BELOW_REDEEMED);
        }
        // Đổi giá / giới hạn chỉ áp dụng cho lượt đổi sau; lượt đã đổi giữ nguyên số điểm đã trừ
        apply(reward, request);
        return RewardResponse.from(reward, redeemed);
    }

    @Override
    @Transactional
    public RewardResponse changeVisibility(Long id, boolean hidden) {
        Reward reward = findById(id);
        // Gửi lại đúng trạng thái hiện tại vẫn 200 (idempotent), giống mở/đóng gian hàng
        reward.setHidden(hidden);
        return toResponse(reward);
    }

    @Override
    @Transactional
    public RewardResponse uploadImage(Long id, byte[] data) {
        Reward reward = findById(id);
        ImageValidator.validate(data);  // sai -> 400, chưa gửi gì lên Cloudinary
        // Lỗi Cloudinary -> ImageStorageException -> rollback, imageUrl giữ nguyên (giống banner sự kiện)
        reward.setImageUrl(imageStorage.upload(data, imagePublicId(id)));
        return toResponse(reward);
    }

    @Override
    @Transactional
    public RewardResponse deleteImage(Long id) {
        Reward reward = findById(id);
        if (reward.getImageUrl() != null) {
            imageStorage.delete(imagePublicId(id));  // lỗi -> 502, DB không đổi, bấm lại được
            reward.setImageUrl(null);
        }
        return toResponse(reward);
    }

    private void apply(Reward reward, RewardRequest request) {
        reward.setName(request.name());
        reward.setDescription(request.description());
        reward.setPointCost(request.pointCost());
        reward.setQuantity(request.quantity());
        reward.setLimitPerMember(request.limitPerMember());
    }

    private RewardResponse toResponse(Reward reward) {
        return RewardResponse.from(reward,
                redemptionRepository.countByRewardIdAndStatusIn(reward.getId(), RedemptionStatus.ACTIVE));
    }

    private Map<Long, Long> redeemedCounts(List<Reward> rewards) {
        if (rewards.isEmpty()) {
            return Map.of();  // IN () rỗng là SQL sai, khỏi gọi DB
        }
        return redemptionRepository.countByRewards(rewards.stream().map(Reward::getId).toList(),
                        RedemptionStatus.ACTIVE).stream()
                .collect(Collectors.toMap(RedemptionRepository.RewardCount::getRewardId,
                        RedemptionRepository.RewardCount::getCount));
    }

    private Reward findById(Long id) {
        return rewardRepository.findById(id).orElseThrow(() -> new NotFoundException(REWARD_NOT_FOUND));
    }

    private static String imagePublicId(Long rewardId) {
        return "feveid/rewards/" + rewardId + "/image";
    }
}
