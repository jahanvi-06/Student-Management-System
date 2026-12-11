package com.sms.enrollment.repository;

import com.sms.enrollment.entity.Enrollment;
import com.sms.enrollment.entity.EnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    boolean existsByStudentIdAndCourseIdAndStatusIn(Long studentId, Long courseId,
                                                    Collection<EnrollmentStatus> statuses);

    /** A null argument means "do not filter on this". */
    @Query("""
            select e from Enrollment e
            where (:studentId is null or e.studentId = :studentId)
              and (:courseId is null or e.courseId = :courseId)
            order by e.enrollmentId
            """)
    List<Enrollment> search(@Param("studentId") Long studentId, @Param("courseId") Long courseId);
}
