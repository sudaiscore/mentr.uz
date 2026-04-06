package uz.mentr.api.payment;

import jakarta.persistence.criteria.JoinType;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, UUID>, JpaSpecificationExecutor<Payment> {

    Optional<Payment> findByIdAndTeacher_Id(UUID id, UUID teacherId);

    Optional<Payment> findByIdAndStudent_Id(UUID id, UUID studentId);

    Optional<Payment> findByIdAndStudent_IdIn(UUID id, Collection<UUID> studentIds);

    Optional<Payment> findByStudent_IdAndBillingMonth(UUID studentId, LocalDate billingMonth);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE Payment p
           SET p.status = :overdueStatus
         WHERE p.teacher.id = :teacherId
           AND p.status IN :openStatuses
           AND p.dueDate < :today
           AND p.outstandingAmount > 0
        """)
    int markOverdueForTeacher(
            @Param("teacherId") UUID teacherId,
            @Param("today") LocalDate today,
            @Param("openStatuses") Collection<PaymentStatus> openStatuses,
            @Param("overdueStatus") PaymentStatus overdueStatus
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE Payment p
           SET p.status = :overdueStatus
         WHERE p.student.id IN :studentIds
           AND p.status IN :openStatuses
           AND p.dueDate < :today
           AND p.outstandingAmount > 0
        """)
    int markOverdueForStudents(
            @Param("studentIds") Collection<UUID> studentIds,
            @Param("today") LocalDate today,
            @Param("openStatuses") Collection<PaymentStatus> openStatuses,
            @Param("overdueStatus") PaymentStatus overdueStatus
    );

    static Specification<Payment> filterBy(
            UUID teacherId,
            Collection<UUID> studentIds,
            UUID groupId,
            LocalDate billingMonth,
            PaymentStatus status
    ) {
        return (root, query, cb) -> {
            if (query != null && query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("student", JoinType.LEFT);
                root.fetch("group", JoinType.LEFT);
                query.distinct(true);
            }

            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();

            if (teacherId != null) {
                predicates.add(cb.equal(root.get("teacher").get("id"), teacherId));
            }
            if (studentIds != null && !studentIds.isEmpty()) {
                predicates.add(root.get("student").get("id").in(studentIds));
            }
            if (groupId != null) {
                predicates.add(cb.equal(root.get("group").get("id"), groupId));
            }
            if (billingMonth != null) {
                predicates.add(cb.equal(root.get("billingMonth"), billingMonth));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }
}
