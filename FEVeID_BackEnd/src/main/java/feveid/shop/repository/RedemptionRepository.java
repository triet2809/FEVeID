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
    @EntityGraph(attributePaths = {"member", "reward", "reward.term", "deliveredBy", "cancelledBy"})
    List<Redemption> findByMemberIdOrderByCreatedAtDescIdDesc(Long memberId);

    // Danh sách đăng ký nhận quà của một kỳ cho HR/BCN: gom theo món, trong món xếp theo tên người
    // (dễ chia quà). "member.account" để lấy email khi xuất CSV
    @EntityGraph(attributePaths = {"member", "member.account", "reward", "reward.term", "deliveredBy", "cancelledBy"})
    List<Redemption> findByRewardTermIdOrderByRewardIdAscMemberFullNameAscIdAsc(Long termId);

    @EntityGraph(attributePaths = {"member", "member.account", "reward", "reward.term", "deliveredBy", "cancelledBy"})
    List<Redemption> findByRewardTermIdAndStatusInOrderByRewardIdAscMemberFullNameAscIdAsc(
            Long termId, Collection<RedemptionStatus> statuses);

    // Khóa đúng 1 dòng redemption khi hủy / trao quà: 2 thao tác cùng lúc trên một lượt phải xếp hàng,
    // người sau thấy trạng thái mới -> 409 (không hoàn điểm 2 lần, không vừa trao vừa hủy).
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
