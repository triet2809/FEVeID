package feveid.shop.service.impl;

import feveid.common.exception.NotFoundException;
import feveid.member.entity.Member;
import feveid.member.repository.MemberRepository;
import feveid.point.repository.PointTransactionRepository;
import feveid.shop.dto.ShopResponse;
import feveid.shop.entity.Reward;
import feveid.shop.enums.RedemptionStatus;
import feveid.shop.repository.RedemptionRepository;
import feveid.shop.repository.RewardRepository;
import feveid.shop.service.ShopService;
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
public class ShopServiceImpl implements ShopService {

    public static final String MEMBER_NOT_FOUND = "Không tìm thấy thành viên";

    private final MemberRepository memberRepository;
    private final TermRepository termRepository;
    private final RewardRepository rewardRepository;
    private final RedemptionRepository redemptionRepository;
    private final PointTransactionRepository pointTransactionRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ShopResponse> getMyShops(String email) {
        Member member = memberRepository.findByAccountEmail(email)
                .orElseThrow(() -> new NotFoundException(MEMBER_NOT_FOUND));

        // Gian hàng đang mở (kể cả chưa có món nào) + mọi món không ẩn của các gian đó, gom theo kỳ
        List<Term> openTerms = termRepository.findByShopOpenOrderByStartDateDesc(true);
        Map<Long, List<Reward>> rewardsByTerm = rewardRepository.findVisibleInOpenShops().stream()
                .collect(Collectors.groupingBy(r -> r.getTerm().getId()));

        List<Long> rewardIds = rewardsByTerm.values().stream().flatMap(List::stream).map(Reward::getId).toList();
        Map<Long, Long> redeemed = toMap(rewardIds.isEmpty() ? List.of()
                : redemptionRepository.countByRewards(rewardIds, RedemptionStatus.ACTIVE));
        Map<Long, Long> mine = toMap(rewardIds.isEmpty() ? List.of()
                : redemptionRepository.countByRewardsAndMember(rewardIds, member.getId(), RedemptionStatus.ACTIVE));

        // Chỉ hiển thị, không khóa gì: lúc bấm đổi (15.3) sẽ kiểm tra lại số dư và số còn lại khi đã khóa
        return openTerms.stream()
                .map(term -> new ShopResponse(
                        term.getId(),
                        term.getName(),
                        pointTransactionRepository.balanceOf(member.getId(), term.getId()),
                        rewardsByTerm.getOrDefault(term.getId(), List.of()).stream()
                                .map(r -> ShopResponse.Item.from(r,
                                        redeemed.getOrDefault(r.getId(), 0L),
                                        mine.getOrDefault(r.getId(), 0L)))
                                .toList()))
                .toList();
    }

    private static Map<Long, Long> toMap(List<RedemptionRepository.RewardCount> counts) {
        return counts.stream().collect(Collectors.toMap(
                RedemptionRepository.RewardCount::getRewardId,
                RedemptionRepository.RewardCount::getCount));
    }
}
