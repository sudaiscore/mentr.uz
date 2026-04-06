package uz.mentr.api.admin;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AdminAuditLogRepository extends JpaRepository<AdminAuditLog, UUID> {

    @EntityGraph(attributePaths = "adminUser")
    List<AdminAuditLog> findTop10ByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = "adminUser")
    List<AdminAuditLog> findTop10ByTargetTypeAndTargetIdOrderByCreatedAtDesc(String targetType, UUID targetId);
}
