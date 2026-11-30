package feveid.shop.repository;

import feveid.shop.entity.Redemption;
import feveid.shop.enums.RedemptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface RedemptionRepository extends JpaRepository<Redemption, Long> {

    // Số lượt đang chiếm của một món (gọi sau khi đã khóa dòng reward)
    long countByRewardIdAndStatusIn(Long rewardId, Collection<RedemptionStatus> statuses);

    // Số lượt đang chiếm của nhiều món trong 1 câu (tránh N+1 khi hiện danh sách).
    // Món chưa ai đổi không có trong kết quả -> coi là 0
    @Query("""
            SELECT r.reward.id AS rewardId, COUNT(r) AS count FROM Redemption r
            WHERE r.reward.id IN :rewardIds AND r.status IN :statuses
            GROUP BY r.reward.id
            """)
    List<RewardCount> countByRewards(@Param("rewardIds") Collection<Long> rewardIds,
                                     @Param("statuses") Collection<RedemptionStatus> statuses);

    // Như trên nhưng chỉ của một người: "tôi đã đổi món này mấy lượt" (giới hạn mỗi người)
    @Query("""
            SELECT r.reward.id AS rewardId, COUNT(r) AS count FROM Redemption r
            WHERE r.reward.id IN :rewardIds AND r.member.id = :memberId AND r.status IN :statuses
            GROUP BY r.reward.id
            """)
    List<RewardCount> countByRewardsAndMember(@Param("rewardIds") Collection<Long> rewardIds,
                                              @Param("memberId") Long memberId,
                                              @Param("statuses") Collection<RedemptionStatus> statuses);

    // Projection: Spring Data tạo object có 2 getter này từ 2 cột "AS rewardId", "AS count"
    interface RewardCount {
        Long getRewardId();

        long getCount();
    }
}
