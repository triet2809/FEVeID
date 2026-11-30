package feveid.shop.repository;

import feveid.shop.entity.Reward;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RewardRepository extends JpaRepository<Reward, Long> {

    // Mọi món của một gian hàng (cả món ẩn) cho HR/BCN
    @EntityGraph(attributePaths = "term")
    List<Reward> findByTermIdOrderByIdAsc(Long termId);

    // Món member thấy: gian hàng đang mở và món không bị ẩn. Kỳ mới nhất trước
    @EntityGraph(attributePaths = "term")
    @Query("""
            SELECT r FROM Reward r
            WHERE r.term.shopOpen = true AND r.hidden = false
            ORDER BY r.term.startDate DESC, r.id ASC
            """)
    List<Reward> findVisibleInOpenShops();

    boolean existsByTermIdAndNameIgnoreCase(Long termId, String name);

    boolean existsByTermIdAndNameIgnoreCaseAndIdNot(Long termId, String name, Long id);

    // SELECT ... FOR UPDATE, giống EventRepository.findByIdForUpdate (Bài 11): ai đang đổi/sửa số lượng
    // món này thì người sau phải chờ, nên "đếm số đã đổi rồi so với quantity" mới đúng
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Reward r WHERE r.id = :id")
    Optional<Reward> findByIdForUpdate(@Param("id") Long id);
}
