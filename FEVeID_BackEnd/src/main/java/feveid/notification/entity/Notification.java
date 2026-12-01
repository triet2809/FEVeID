package feveid.notification.entity;

import feveid.department.entity.Department;
import feveid.member.entity.Member;
import feveid.notification.enums.NotificationCategory;
import feveid.notification.enums.NotificationScope;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@Entity
@Table(name = "notifications")
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Không đổi sau khi gửi (người nhận đã được chốt lúc gửi)
    @Enumerated(EnumType.STRING)
    @Column(name = "scope", nullable = false, length = 20, updatable = false)
    private NotificationScope scope;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 20)
    private NotificationCategory category;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "body", nullable = false, columnDefinition = "TEXT")
    private String body;

    @Column(name = "link", length = 300)
    private String link;

    @Column(name = "important", nullable = false)
    private boolean important;

    // null = hệ thống tự gửi
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_member_id", updatable = false)
    private Member createdBy;

    // Chỉ có ý nghĩa khi scope = DEPARTMENT. Không cho sửa sau khi gửi nên không cần cascade
    @ManyToMany
    @JoinTable(name = "notification_departments",
            joinColumns = @JoinColumn(name = "notification_id"),
            inverseJoinColumns = @JoinColumn(name = "department_id"))
    @Builder.Default
    private Set<Department> departments = new HashSet<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
