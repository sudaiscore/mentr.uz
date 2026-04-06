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
import uz.mentr.api.group.Group;
import uz.mentr.api.user.profile.StudentProfile;
import uz.mentr.api.user.profile.TeacherProfile;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(
    name = "payments",
    indexes = {
        @Index(name = "idx_payments_teacher_id", columnList = "teacher_id"),
        @Index(name = "idx_payments_student_id", columnList = "student_id"),
        @Index(name = "idx_payments_group_id", columnList = "group_id"),
        @Index(name = "idx_payments_status", columnList = "status"),
        @Index(name = "idx_payments_due_date", columnList = "due_date")
    },
    uniqueConstraints = @UniqueConstraint(
        name = "uq_payments_student_billing_month",
        columnNames = {"student_id", "billing_month"}
    )
)
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = {"teacher", "student", "group"})
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class Payment extends BaseEntityWithId {

    @EqualsAndHashCode.Include
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_payments_teacher"))
    private TeacherProfile teacher;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_payments_student"))
    private StudentProfile student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id",
            foreignKey = @ForeignKey(name = "fk_payments_group"))
    private Group group;

    @Column(name = "billing_month", nullable = false, columnDefinition = "DATE")
    private LocalDate billingMonth;

    @Column(name = "expected_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal expectedAmount;

    @Column(name = "paid_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @Column(name = "outstanding_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal outstandingAmount;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "status", nullable = false, columnDefinition = "payment_status")
    private PaymentStatus status = PaymentStatus.unpaid;

    @Column(name = "due_date", nullable = false, columnDefinition = "DATE")
    private LocalDate dueDate;

    @PrePersist
    protected void onPersist() {
        super.onCreate();
        if (paidAmount == null) {
            paidAmount = BigDecimal.ZERO;
        }
    }
}
