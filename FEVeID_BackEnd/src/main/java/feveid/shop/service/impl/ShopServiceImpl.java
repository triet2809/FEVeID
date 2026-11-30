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
import feveid.shop.repository.RedemptionRepository;
import feveid.shop.repository.RewardRepository;
import feveid.shop.service.ShopService;
import feveid.term.entity.Term;
import feveid.term.repository.TermRepository;
import lombok.RequiredArgsConstructor;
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

    // LÕI 15.3 – CHỦ DỰ ÁN TỰ VIẾT. Thứ tự giống PointServiceImpl.adjust + RegistrationServiceImpl.register:
    // khóa -> kiểm tra -> ghi. Chạy RedemptionTest để biết xong chưa (22 test, gồm 4 test đồng thời race_*)
    @Override
    @Transactional
    public RedemptionResponse redeem(String email, Long rewardId) {
        // TODO 1. Khóa dòng member (Q1: chặn âm điểm khi 1 người đổi 2 món cùng lúc).
        //    Có email chứ chưa có id: findByAccountEmail lấy id, rồi memberRepository.findByIdForUpdate(id)
        //    Không thấy -> NotFoundException(MEMBER_NOT_FOUND)

        // TODO 2. Khóa dòng reward: rewardRepository.findByIdForUpdate(rewardId)
        //    Không thấy HOẶC đang ẩn (isHidden) -> NotFoundException(REWARD_NOT_FOUND)
        //    Gợi ý: Optional có .filter(...) trước .orElseThrow(...)

        // TODO 3. Gian hàng của kỳ chứa món quà (reward.getTerm()) đang đóng -> ConflictException(SHOP_CLOSED)

        // TODO 4. Hết quà: số lượt đang chiếm (redemptionRepository.countByRewardIdAndStatusIn(...,
        //    RedemptionStatus.ACTIVE)) >= quantity -> ConflictException(SOLD_OUT)

        // TODO 5. Giới hạn mỗi người: limitPerMember khác null VÀ số lượt CỦA TÔI với món này
        //    (countByRewardIdAndMemberIdAndStatusIn) >= limitPerMember -> ConflictException(LIMIT_REACHED)

        // TODO 6. Số dư của KỲ CHỨA MÓN QUÀ (pointTransactionRepository.balanceOf(memberId, termId))
        //    < pointCost -> ConflictException(NOT_ENOUGH_POINTS). Không dùng kỳ hiện tại!

        // TODO 7. Ghi 2 thứ:
        //    a) redemptionRepository.save(Redemption.builder()... status RESERVED, pointsSpent = giá lúc này)
        //    b) pointTransactionRepository.save(PointTransaction.builder()... type REDEEM,
        //       amount = -pointsSpent (số ÂM), term = kỳ của món quà, redemption = lượt vừa lưu)
        //    return RedemptionResponse.from(lượt đổi vừa lưu);

        throw new UnsupportedOperationException("TODO 15.3: redeem");
    }

    // LÕI 15.3 – CHỦ DỰ ÁN TỰ VIẾT.
    // Hủy chỉ làm số dư TĂNG và số đã đổi GIẢM -> không kiểm tra nào bị phá -> không cần khóa member hay reward (Q5).
    // Chỉ cần chặn hủy 2 lần (2 dòng REFUND) -> khóa đúng dòng redemption
    @Override
    @Transactional
    public RedemptionResponse cancel(String email, Long redemptionId) {
        // TODO 1. Người bấm hủy: memberRepository.findByAccountEmail(email) (gọi là actor)

        // TODO 2. Khóa dòng redemption: redemptionRepository.findByIdForUpdate(redemptionId)
        //    Không thấy -> NotFoundException(REDEMPTION_NOT_FOUND)

        // TODO 3. isOwner = lượt đổi này là của actor (so sánh id bằng .equals, KHÔNG dùng == với Long)
        //    isStaff = isStaff(actor) (helper ở cuối file)
        //    Không phải chủ và không phải HR/BCN -> NotFoundException(REDEMPTION_NOT_FOUND) (404, không phải 403)

        // TODO 4. Trạng thái khác RESERVED (đã trao / đã hủy) -> ConflictException(NOT_RESERVED)

        // TODO 5. Không phải HR/BCN và gian hàng của kỳ đó đã đóng -> ConflictException(SHOP_CLOSED)

        // TODO 6. Ghi:
        //    a) setStatus(CANCELLED), setCancelledAt(clock.instant()), setCancelledBy(isOwner ? null : actor)
        //       (entity đang được quản lý: không cần save, commit thì Hibernate tự UPDATE)
        //    b) dòng REFUND, amount = +pointsSpent (KHÔNG phải reward.getPointCost(): HR có thể đã đổi giá),
        //       member = CHỦ lượt đổi (không phải actor: HR hủy giúp thì điểm về cho member),
        //       term = kỳ của món quà, redemption = lượt này
        //    return RedemptionResponse.from(redemption);

        throw new UnsupportedOperationException("TODO 15.3: cancel");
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
