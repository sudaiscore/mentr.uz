package uz.mentr.api.user.profile;

import jakarta.persistence.*;
import lombok.*;
import uz.mentr.api.common.entity.BaseEntityWithId;
import uz.mentr.api.user.User;

/**
 * Extended profile for TEACHER users.
 * <p>
 * teacher_profiles.id is also the <strong>tenant ID</strong> for all
 * business data on the platform. Every student, group, lesson, payment etc.
 * is scoped by teacher_id referencing this table's id.
 */
@Entity
@Table(
    name = "teacher_profiles",
    uniqueConstraints = @UniqueConstraint(name = "uq_teacher_profiles_user", columnNames = "user_id")
)
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = "user")
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class TeacherProfile extends BaseEntityWithId {

    @EqualsAndHashCode.Include
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_teacher_profiles_user"))
    private User user;

    @Column(name = "full_name", nullable = false, length = 255)
    private String fullName;

    @Column(name = "brand_name", length = 255)
    private String brandName;

    // NOTE: createdAt is inherited from BaseEntityWithId/BaseEntity.
    // updatedAt is maintained via BaseEntity + DB trigger.
}
