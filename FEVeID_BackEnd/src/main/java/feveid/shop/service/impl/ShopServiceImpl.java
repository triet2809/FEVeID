package feveid.shop.service.impl;

import feveid.account.enums.AccountRole;
import feveid.common.exception.ConflictException;
import feveid.common.exception.NotFoundException;
import feveid.member.entity.Member;
import feveid.member.repository.MemberRepository;
import feveid.point.entity.PointTransaction;
import feveid.point.enums.PointTransactionType;
import feveid.point.repository.PointTransactionRepository;
import feveid.shop.dto.RedemptionResponse;
import feveid.shop.dto.ShopResponse;
import feveid.shop.entity.Redemption;
import feveid.shop.entity.Reward;
import feveid.shop.enums.RedemptionStatus;
import feveid.shop.events.RedemptionCancelledByStaffEvent;
import feveid.shop.repository.RedemptionRepository;
import feveid.shop.repository.RewardRepository;
import feveid.shop.service.ShopService;
import feveid.term.entity.Term;
import feveid.term.repository.TermRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ShopServiceImpl implements ShopService {

    // Thông báo lỗi dùng chung với test (ShopTest, RedemptionTest)
    public static final String MEMBER_NOT_FOUND = "Không tìm thấy thành viên";
    public static final String REWARD_NOT_FOUND = "Không tìm thấy phần quà";
    public static final String REDEMPTION_NOT_FOUND = "Không tìm thấy lượt đổi quà";
    public static final String SHOP_CLOSED = "Gian hàng của kỳ này đang đóng";
    public static final String SOLD_OUT = "Phần quà đã hết";
    public static final String LIMIT_REACHED = "Bạn đã đổi tối đa số lượt cho phần quà này";
    public static final String NOT_ENOUGH_POINTS = "Không đủ điểm của kỳ này để đổi quà";
    public static final String NOT_RESERVED = "Chỉ hủy được lượt đổi đang chờ nhận quà";

    private final MemberRepository memberRepository;
    private final TermRepository termRepository;
    private final RewardRepository rewardRepository;
    private final RedemptionRepository redemptionRepository;
    private final PointTransactionRepository pointTransactionRepository;
    private final Clock clock;
    private final ApplicationEventPublisher eventPublisher;

    // LÕI 15.3 – CHỦ DỰ ÁN TỰ VIẾT. Thứ tự giống PointServiceImpl.adjust + RegistrationServiceImpl.register:
    // khóa -> kiểm tra -> ghi. Chạy RedemptionTest để biết xong chưa (22 test, gồm 4 test đồng thời race_*)
    @Override
    @Transactional
    public RedemptionResponse redeem(String email, Long rewardId) {
        // 1. Khóa dòng member: 2 lần đổi của cùng 1 người (kể cả 2 món khác nhau) phải xếp hàng ở đây
        // nếu không cả 2 cùng thấy số dư cũ -> âm điểm
        Member me = memberRepository.findByAccountEmail(email)
                .orElseThrow(() -> new NotFoundException(MEMBER_NOT_FOUND));
        Member member = memberRepository.findByIdForUpdate(me.getId())
                .orElseThrow(() -> new NotFoundException(MEMBER_NOT_FOUND));
        // 2. Khóa dòng reward: 2 người tranh món cuối thì phải xếp hàng. Món ẩn = như không tồn tại đối với member
        Reward reward = rewardRepository.findByIdForUpdate(rewardId)
                .filter(r -> !r.isHidden())
                .orElseThrow(() -> new NotFoundException(REWARD_NOT_FOUND));
        Term term = reward.getTerm();
        // 3. Chỉ đổi khi gian hàng của kỳ đó mở
        if (!term.isShopOpen()) {
            throw new ConflictException(SHOP_CLOSED);
        }
        // 4. Còn hàng (chỉ đúng vì đã khóa reward ở bước 2)
        if (redemptionRepository.countByRewardIdAndStatusIn(reward.getId(), RedemptionStatus.ACTIVE)
                >= reward.getQuantity()) {
            throw new ConflictException(SOLD_OUT);
        }
        // 5. Giới hạn mỗi người (null = không giới hạn)
        if (reward.getLimitPerMember() != null
                && redemptionRepository.countByRewardIdAndMemberIdAndStatusIn(reward.getId(), member.getId(), RedemptionStatus.ACTIVE)
                >= reward.getLimitPerMember()) {
            throw new ConflictException(LIMIT_REACHED);
        }
        // 6. Đủ điểm của kỳ chứa món quà (không phải kỳ hiện tại); chỉ đúng vì đã khóa member ở bước 1
        if (pointTransactionRepository.balanceOf(member.getId(), term.getId()) < reward.getPointCost()) {
            throw new ConflictException(NOT_ENOUGH_POINTS);
        }
        // 7. Ghi: lượt đổi (chụp lại số điểm) + dòng trừ điểm trong sổ cái gắn với lượt đổi đó
        Redemption redemption = redemptionRepository.save(Redemption.builder()
                .reward(reward)
                .member(member)
                .status(RedemptionStatus.RESERVED)
                .pointsSpent(reward.getPointCost())
                .build());
        pointTransactionRepository.save(PointTransaction.builder()
                .member(member)
                .term(term)
                .amount(-redemption.getPointsSpent())   // số ÂM = trừ điểm
                .type(PointTransactionType.REDEEM)
                .redemption(redemption)
                .build());
        return RedemptionResponse.from(redemption);
    }

    // LÕI 15.3 – CHỦ DỰ ÁN TỰ VIẾT.
    // Hủy chỉ làm số dư TĂNG và số đã đổi GIẢM -> không kiểm tra nào bị phá -> không cần khóa member hay reward (Q5).
    // Chỉ cần chặn hủy 2 lần (2 dòng REFUND) -> khóa đúng dòng redemption
    @Override
    @Transactional
    public RedemptionResponse cancel(String email, Long redemptionId) {
        // 1. Người bấm hủy (có thể là chủ lượt đổi, hoặc HR/BCN hủy giúp)
        Member actor = memberRepository.findByAccountEmail(email)
                .orElseThrow(() -> new NotFoundException(MEMBER_NOT_FOUND));

        // 2. Khóa dòng redemption: lần hủy thứ hai phải chờ, rồi thấy CANCELLED ở bước 4
        Redemption redemption = redemptionRepository.findByIdForUpdate(redemptionId)
                .orElseThrow(() -> new NotFoundException(REDEMPTION_NOT_FOUND));

        // 3. Member thường chỉ thấy lượt của mình: lượt người khác trả 404 (không lộ là có tồn tại)
        boolean isOwner = redemption.getMember().getId().equals(actor.getId());  // Long: dùng equals, không ==
        boolean isStaff = isStaff(actor);
        if (!isOwner && !isStaff) {
            throw new NotFoundException(REDEMPTION_NOT_FOUND);
        }

        // 4. Đã trao hoặc đã hủy thì thôi
        if (redemption.getStatus() != RedemptionStatus.RESERVED) {
            throw new ConflictException(NOT_RESERVED);
        }

        // 5. Member tự hủy khi gian hàng còn mở; HR/BCN hủy giúp bất cứ lúc nào
        Reward reward = redemption.getReward();
        if (!isStaff && !reward.getTerm().isShopOpen()) {
            throw new ConflictException(SHOP_CLOSED);
        }

        // 6. Ghi: đổi trạng thái (dirty checking, không cần save) + hoàn ĐÚNG số đã trừ vào kỳ của món quà
        redemption.setStatus(RedemptionStatus.CANCELLED);
        redemption.setCancelledAt(clock.instant());
        redemption.setCancelledBy(isOwner ? null : actor);
        pointTransactionRepository.save(PointTransaction.builder()
                .member(redemption.getMember())         // chủ lượt đổi, KHÔNG phải actor
                .term(reward.getTerm())
                .amount(redemption.getPointsSpent())    // số DƯƠNG = hoàn điểm; không dùng reward.getPointCost()
                .type(PointTransactionType.REFUND)
                .redemption(redemption)
                .build());
        // Chỉ báo khi người khác (HR/BCN) hủy giúp: chủ lượt tự hủy thì họ đã biết rồi
        if (!isOwner) {
            eventPublisher.publishEvent(new RedemptionCancelledByStaffEvent(redemption.getId(),
                    redemption.getMember().getId(), reward.getName(), redemption.getPointsSpent()));
        }
        return RedemptionResponse.from(redemption);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RedemptionResponse> getMyRedemptions(String email) {
        Member member = memberRepository.findByAccountEmail(email)
                .orElseThrow(() -> new NotFoundException(MEMBER_NOT_FOUND));
        return redemptionRepository.findByMemberIdOrderByCreatedAtDescIdDesc(member.getId()).stream()
                .map(RedemptionResponse::from)
                .toList();
    }

    private static boolean isStaff(Member member) {
        AccountRole role = member.getAccount().getRole();
        return role == AccountRole.HR || role == AccountRole.PRESIDENT;
    }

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
