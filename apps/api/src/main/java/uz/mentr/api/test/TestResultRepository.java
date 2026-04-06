package uz.mentr.api.test;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Repository
public interface TestResultRepository extends JpaRepository<TestResult, UUID> {

    List<TestResult> findAllByTestIdAndTeacherId(UUID testId, UUID teacherId);

    List<TestResult> findAllByTestId(UUID testId);

    Optional<TestResult> findByTestIdAndStudentId(UUID testId, UUID studentId);

    @Query("""
        SELECT tr FROM TestResult tr
        WHERE tr.test.id    = :testId
          AND tr.student.id IN :studentIds
        """)
    List<TestResult> findAllByTestIdAndStudentIdIn(
            @Param("testId")     UUID testId,
            @Param("studentIds") Set<UUID> studentIds
    );

    @Query("""
        SELECT tr FROM TestResult tr
        JOIN FETCH tr.student
        WHERE tr.test.id    = :testId
          AND tr.teacher.id = :teacherId
        ORDER BY tr.rankInGroup ASC NULLS LAST,
                 tr.createdAt  ASC
        """)
    List<TestResult> findRankingByTestId(
            @Param("testId")    UUID testId,
            @Param("teacherId") UUID teacherId
    );
}
