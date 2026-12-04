package com.nebras.rating;

import com.nebras.classroom.StudentRepository;
import com.nebras.rating.RatingDtos.*;
import com.nebras.security.Access;
import com.nebras.security.AuthUser;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RatingService {
    private final RatingRepository ratings;
    private final StudentRepository students;
    private final Access access;

    public RatingService(RatingRepository ratings, StudentRepository students, Access access) {
        this.ratings = ratings; this.students = students; this.access = access;
    }

    /** "2026-11" ← أول يوم في الشهر. أي صيغة أخرى = 400. */
    public static LocalDate monthStart(String month) {
        try {
            return YearMonth.parse(month).atDay(1);
        } catch (DateTimeParseException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "الشهر يجب أن يكون بصيغة YYYY-MM");
        }
    }

    @Transactional(readOnly = true)
    public List<RatingRow> sheet(AuthUser u, long classroomId, String month) {
        if (!access.teachesClassroom(u, classroomId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return ratings.classroomSheet(classroomId, monthStart(month));
    }

    /** المعلم يقيّم طلاب فصله لشهر. إعادة الحفظ تحدّث التقييم ولا تكرره. */
    @Transactional
    public SaveResult save(AuthUser u, SaveRequest r) {
        if (!access.teachesClassroom(u, r.classroomId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        LocalDate month = monthStart(r.month());
        for (Entry e : r.entries()) {
            if (!students.existsByUserIdAndClassroomId(e.studentId(), r.classroomId()))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "الطالب " + e.studentId() + " ليس في هذا الفصل");
            Rating rating = ratings.findByStudentIdAndRatingMonth(e.studentId(), month).orElseGet(Rating::new);
            rating.setStudentId(e.studentId());
            rating.setRatingMonth(month);
            rating.setTeacherId(u.id());
            rating.setCommitment(e.commitment());
            rating.setParticipation(e.participation());
            rating.setHomework(e.homework());
            rating.setBehavior(e.behavior());
            rating.setNote(e.note() == null || e.note().isBlank() ? null : e.note().trim());
            ratings.save(rating);
        }
        return new SaveResult(r.entries().size());
    }

    /** آخر 12 تقييمًا شهريًا لطالب (الأحدث أولًا). */
    @Transactional(readOnly = true)
    public List<HistoryItem> history(AuthUser u, long studentId) {
        if (!access.canViewStudent(u, studentId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return ratings.findTop12ByStudentIdOrderByRatingMonthDesc(studentId).stream()
                .map(r -> new HistoryItem(r.getRatingMonth(), r.getCommitment(), r.getParticipation(), r.getHomework(),
                        r.getBehavior(), average(r), r.getNote()))
                .toList();
    }

    static double average(Rating r) {
        double avg = (r.getCommitment() + r.getParticipation() + r.getHomework() + r.getBehavior()) / 4.0;
        return Math.round(avg * 10) / 10.0;
    }
}
