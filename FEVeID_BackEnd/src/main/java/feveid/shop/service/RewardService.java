package feveid.shop.service;

import feveid.shop.dto.RewardRequest;
import feveid.shop.dto.RewardResponse;

import java.util.List;

// Quản lý phần quà cho HR/BCN (requirements.md 11.4)
public interface RewardService {
    List<RewardResponse> getRewards(Long termId);

    RewardResponse createReward(Long termId, RewardRequest request);

    RewardResponse updateReward(Long id, RewardRequest request);

    RewardResponse changeVisibility(Long id, boolean hidden);

    RewardResponse uploadImage(Long id, byte[] data);

    RewardResponse deleteImage(Long id);
}
