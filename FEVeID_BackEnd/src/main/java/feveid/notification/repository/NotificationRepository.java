package feveid.notification.repository;

import feveid.notification.entity.Notification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    // Trang "Đã gửi" của Trưởng/Phó ban: thông báo do mình tạo. Lấy kèm người tạo trong cùng câu SELECT (tránh N+1)
    @EntityGraph(attributePaths = "createdBy")
    List<Notification> findByCreatedByIdOrderByCreatedAtDescIdDesc(Long memberId);

    // PRESIDENT thấy mọi thông báo do người đăng (bỏ thông báo hệ thống)
    @EntityGraph(attributePaths = "createdBy")
    List<Notification> findByCreatedByIsNotNullOrderByCreatedAtDescIdDesc();

    // Tên các ban của nhiều thông báo trong 1 câu (thay vì mỗi thông báo một câu khi đọc n.departments)
    @Query("""
            SELECT n.id AS notificationId, d.name AS departmentName FROM Notification n
            JOIN n.departments d
            WHERE n.id IN :ids
            ORDER BY d.name
            """)
    List<DepartmentNameRow> findDepartmentNames(@Param("ids") Collection<Long> ids);

    interface DepartmentNameRow {
        Long getNotificationId();

        String getDepartmentName();
    }
}
