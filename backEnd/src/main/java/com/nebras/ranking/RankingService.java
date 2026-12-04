package com.nebras.ranking;

import com.nebras.classroom.StudentProfile;
import com.nebras.classroom.StudentRepository;
import com.nebras.ranking.RankingDtos.*;
import com.nebras.rating.RatingRepository;
import com.nebras.rating.RatingRow;
import com.nebras.rating.RatingService;
import com.nebras.security.Access;
import com.nebras.security.AuthUser;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RankingService {
    private final RatingRepository ratings;
    private final StudentRepository students;
    private final Access access;

    public RankingService(RatingRepository ratings, StudentRepository students, Access access) {
        this.ratings = ratings; this.students = students; this.access = access;
    }

    /** للمعلم: الترتيب الكامل، ومن لم يُقيَّم بعد. */
    @Transactional(readOnly = true)
    public ClassroomTop classroomTop(AuthUser u, long classroomId, String month) {
        if (!access.teachesClassroom(u, classroomId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        List<RatingRow> rows = ratings.classroomSheet(classroomId, RatingService.monthStart(month));
        List<Unrated> unrated = rows.stream().filter(r -> !RankingCalculator.complete(r))
                .map(r -> new Unrated(r.studentId(), r.fullName())).toList();
        return new ClassroomTop(month, RankingCalculator.rank(rows), unrated);
    }

    /** للطالب وولي أمره: أول 3 (بالأسماء) وترتيب الطالب نفسه فقط، لا الترتيب الكامل. */
    @Transactional(readOnly = true)
    public StudentTop studentTop(AuthUser u, long studentId, String month) {
        if (!access.canViewStudent(u, studentId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        StudentProfile profile = students.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "الطالب غير مسجل في فصل"));
        List<RankedStudent> ranked = RankingCalculator.rank(
                ratings.classroomSheet(profile.getClassroomId(), RatingService.monthStart(month)));

        List<PodiumEntry> podium = ranked.stream().filter(r -> r.rank() <= 3)
                .map(r -> new PodiumEntry(r.rank(), r.fullName(), r.score())).toList();
        MyPlace me = ranked.stream().filter(r -> r.studentId() == studentId).findFirst()
                .map(r -> new MyPlace(r.rank(), r.score())).orElse(null);
        return new StudentTop(month, podium, me, ranked.size());
    }
}
