package uz.mentr.api.user;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcType;
import org.hibernate.dialect.PostgreSQLEnumJdbcType;
import uz.mentr.api.auth.entity.RefreshToken;
import uz.mentr.api.common.entity.BaseEntityWithId;
import uz.mentr.api.user.profile.ParentProfile;
import uz.mentr.api.user.profile.StudentProfile;
import uz.mentr.api.user.profile.TeacherProfile;

import java.util.ArrayList;
import java.util.List;

/**
 * Core identity entity — one row per platform user.
 * <p>
 * Role determines which profile table holds extended data:
 * <ul>
 *   <li>TEACHER    → teacher_profiles    (via {@link TeacherProfile})</li>
 *   <li>PARENT     → parent_profiles     (via {@link ParentProfile})</li>
 *   <li>STUDENT    → student_profiles    (via {@link StudentProfile}, optional link)</li>
 *   <li>SUPER_ADMIN → no separate profile table</li>
 * </ul>
 */
@Entity
@Table(
    name = "users",
    uniqueConstraints = @UniqueConstraint(name = "uq_users_phone", columnNames = "phone")
)
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = {"passwordHash", "refreshTokens", "teacherProfile", "parentProfile", "studentProfile"})
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class User extends BaseEntityWithId {

    @EqualsAndHashCode.Include
    @Column(name = "phone", nullable = false, length = 20)
    private String phone;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "role", nullable = false, columnDefinition = "user_role")
    private UserRole role;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    // ─── Relationships ─────────────────────────────────────────────────────

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY, optional = true)
    private TeacherProfile teacherProfile;

    @OneToOne(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY, optional = true)
    private ParentProfile parentProfile;

    /**
     * When a STUDENT user links to a teacher-registered student row.
     * Null until the student account is connected.
     */
    @OneToOne(mappedBy = "user", fetch = FetchType.LAZY, optional = true)
    private StudentProfile studentProfile;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<RefreshToken> refreshTokens = new ArrayList<>();
}
