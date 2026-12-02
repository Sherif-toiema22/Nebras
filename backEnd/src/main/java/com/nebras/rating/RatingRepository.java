package com.nebras.rating;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RatingRepository extends JpaRepository<Rating, Long> {
    Optional<Rating> findByStudentIdAndRatingMonth(Long studentId, LocalDate month);
    List<Rating> findTop12ByStudentIdOrderByRatingMonthDesc(Long studentId);

    @Query("select new com.nebras.rating.RatingRow(s.userId, u.fullName, r.commitment, r.participation, r.homework, r.behavior, r.note) "
         + "from StudentProfile s join User u on u.id = s.userId "
         + "left join Rating r on r.studentId = s.userId and r.ratingMonth = :month "
         + "where s.classroomId = :cid order by u.fullName")
    List<RatingRow> classroomSheet(@Param("cid") Long classroomId, @Param("month") LocalDate month);
}
