package uz.mentr.api.notification;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    @Query("""
        SELECT n FROM Notification n
        WHERE n.user.id = :userId
        ORDER BY n.createdAt DESC
        """)
    Page<Notification> findPageByUserId(@Param("userId") UUID userId, Pageable pageable);

    @Query("""
        SELECT n FROM Notification n
        WHERE n.user.id = :userId
          AND n.isRead = false
        ORDER BY n.createdAt DESC
        """)
    Page<Notification> findUnreadPageByUserId(@Param("userId") UUID userId, Pageable pageable);

    @Query("""
        SELECT n FROM Notification n
        WHERE n.user.id = :userId
          AND n.eventType = :eventType
        ORDER BY n.createdAt DESC
        """)
    Page<Notification> findPageByUserIdAndEventType(
            @Param("userId") UUID userId,
            @Param("eventType") NotificationEventType eventType,
            Pageable pageable
    );

    @Query("""
        SELECT n FROM Notification n
        WHERE n.user.id = :userId
          AND n.eventType = :eventType
          AND n.isRead = false
        ORDER BY n.createdAt DESC
        """)
    Page<Notification> findUnreadPageByUserIdAndEventType(
            @Param("userId") UUID userId,
            @Param("eventType") NotificationEventType eventType,
            Pageable pageable
    );

    Optional<Notification> findByIdAndUserId(UUID id, UUID userId);

    @Modifying
    @Query("""
        UPDATE Notification n
        SET n.isRead = true,
            n.readAt = :readAt
        WHERE n.user.id = :userId
          AND n.isRead = false
        """)
    int markAllReadByUserId(@Param("userId") UUID userId, @Param("readAt") Instant readAt);
}
