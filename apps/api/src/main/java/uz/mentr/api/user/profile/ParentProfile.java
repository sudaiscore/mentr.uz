package uz.mentr.api.user.profile;

import jakarta.persistence.*;
import lombok.*;
import uz.mentr.api.common.entity.BaseEntityWithId;
import uz.mentr.api.user.User;

/**
 * Extended profile for PARENT users.
 * Parents are linked to students via the canonical student_parents join table.
 */
@Entity
@Table(
    name = "parent_profiles",
    uniqueConstraints = @UniqueConstraint(name = "uq_parent_profiles_user", columnNames = "user_id")
)
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = "user")
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class ParentProfile extends BaseEntityWithId {

    @EqualsAndHashCode.Include
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_parent_profiles_user"))
    private User user;

    @Column(name = "full_name", nullable = false, length = 255)
    private String fullName;
}

