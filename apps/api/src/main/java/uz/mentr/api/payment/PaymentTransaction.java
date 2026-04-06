package uz.mentr.api.payment;

import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.JdbcType;
import org.hibernate.dialect.PostgreSQLEnumJdbcType;
import uz.mentr.api.common.entity.BaseEntityWithId;
import uz.mentr.api.user.profile.StudentProfile;
import uz.mentr.api.user.profile.TeacherProfile;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
    name = "payment_transactions",
    indexes = {
        @Index(name = "idx_payment_transactions_payment_id", columnList = "payment_id"),
        @Index(name = "idx_payment_transactions_teacher_id", columnList = "teacher_id"),
        @Index(name = "idx_payment_transactions_student_id", columnList = "student_id")
    }
)
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = {"teacher", "payment", "student"})
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class PaymentTransaction extends BaseEntityWithId {

    @EqualsAndHashCode.Include
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_payment_transactions_teacher"))
    private TeacherProfile teacher;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_payment_transactions_payment"))
    private Payment payment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_payment_transactions_student"))
    private StudentProfile student;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "method", nullable = false, columnDefinition = "payment_method")
    private PaymentMethod method;

    @Column(name = "transaction_reference", length = 255)
    private String transactionReference;

    @Column(name = "paid_by_user_id", columnDefinition = "UUID")
    private UUID paidByUserId;

    @Column(name = "received_by_user_id", columnDefinition = "UUID")
    private UUID receivedByUserId;

    @Column(name = "notes")
    private String notes;

    @Column(name = "paid_at", nullable = false, columnDefinition = "TIMESTAMPTZ")
    private Instant paidAt;
}
