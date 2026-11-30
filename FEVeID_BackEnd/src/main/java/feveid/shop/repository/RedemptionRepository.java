package feveid.shop.repository;

import feveid.shop.entity.Redemption;
import feveid.shop.enums.RedemptionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RedemptionRepository extends JpaRepository<Redemption, Long> {

    // Số lượt đang chiếm của một món (gọi sau khi đã khóa dòng reward)
    long countByRewardIdAndStatusIn(Long rewardId, Collection<RedemptionStatus> statuses);

    // Số lượt một người đang giữ của một món: kiểm tra limit_per_member khi đổi
    long countByRewardIdAndMemberIdAndStatusIn(Long rewardId, Long memberId, Collection<RedemptionStatus> statuses);

    // "Quà của tôi", mới nhất trước. Lấy kèm reward + kỳ trong 1 câu (tránh N+1)
    @EntityGraph(attributePaths = {"reward", "reward.term", "cancelledBy"})
    List<Redemption> findByMemberIdOrderByCreatedAtDescIdDesc(Long memberId);

    // Khóa đúng 1 dòng redemption khi hủy (sau này cả khi trao quà): 2 lần hủy cùng lúc phải xếp hàng,
    // người sau thấy CANCELLED -> 409 thay vì hoàn điểm lần 2.
    // Không JOIN FETCH ở đây: Postgres FOR UPDATE sẽ khóa luôn dòng của mọi bảng được JOIN (reward, member)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Redemption r WHERE r.id = :id")
    Optional<Redemption> findByIdForUpdate(@Param("id") Long id);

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
