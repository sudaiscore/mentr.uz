package uz.mentr.api.admin;

import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import uz.mentr.api.common.entity.BaseEntityWithId;
import uz.mentr.api.user.User;

import java.util.UUID;

@Entity
@Table(
    name = "admin_audit_logs",
    indexes = {
        @Index(name = "idx_admin_audit_logs_admin_user_id", columnList = "admin_user_id"),
        @Index(name = "idx_admin_audit_logs_target", columnList = "target_type, target_id"),
        @Index(name = "idx_admin_audit_logs_created_at", columnList = "created_at")
    }
)
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = "adminUser")
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class AdminAuditLog extends BaseEntityWithId {

    @EqualsAndHashCode.Include
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "admin_user_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_admin_audit_logs_admin_user"))
    private User adminUser;

    @Column(name = "action", nullable = false, length = 100)
    private String action;

    @Column(name = "target_type", length = 50)
    private String targetType;

    @Column(name = "target_id", columnDefinition = "UUID")
    private UUID targetId;

    @Column(name = "description")
    private String description;
}
