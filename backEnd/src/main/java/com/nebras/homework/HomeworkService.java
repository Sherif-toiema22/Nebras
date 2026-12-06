package com.nebras.homework;

import com.nebras.classroom.ParentLink;
import com.nebras.classroom.ParentLinkRepository;
import com.nebras.classroom.StudentProfile;
import com.nebras.classroom.StudentRepository;
import com.nebras.homework.HomeworkDtos.*;
import com.nebras.notification.NotificationService;
import com.nebras.rating.RatingService;
import com.nebras.security.Access;
import com.nebras.security.AuthUser;
import com.nebras.user.User;
import com.nebras.user.UserRepository;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class HomeworkService {
    /** يوم التسليم يُحسب بتوقيت القاهرة مهما كان توقيت الخادم. */
    static final ZoneId ZONE = ZoneId.of("Africa/Cairo");
    private static final Set<HomeworkStatus> DONE = EnumSet.of(HomeworkStatus.SUBMITTED, HomeworkStatus.LATE);

    private final HomeworkRepository homework;
    private final HomeworkSubmissionRepository submissions;
    private final HomeworkReminderRepository reminders;
    private final StudentRepository students;
    private final UserRepository users;
    private final ParentLinkRepository links;
    private final NotificationService notifications;
    private final Access access;

    public HomeworkService(HomeworkRepository homework, HomeworkSubmissionRepository submissions,
                           HomeworkReminderRepository reminders, StudentRepository students, UserRepository users,
                           ParentLinkRepository links, NotificationService notifications, Access access) {
        this.homework = homework; this.submissions = submissions; this.reminders = reminders;
        this.students = students; this.users = users; this.links = links;
        this.notifications = notifications; this.access = access;
    }

    // ---------- أدوات ----------

    private static OffsetDateTime endOfDay(LocalDate day) {
        return day.atTime(23, 59).atZone(ZONE).toOffsetDateTime();
    }

    private static LocalDate dayOf(OffsetDateTime dueAt) {
        return dueAt.atZoneSameInstant(ZONE).toLocalDate();
    }

    private static boolean overdue(Homework h) {
        return OffsetDateTime.now().isAfter(h.getDueAt());
    }

    private Homework find(long id) {
        return homework.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "الواجب غير موجود"));
    }

    /** يجلب الواجب ويتأكد أن المستخدم معلم فصله أو مدير. */
    private Homework owned(AuthUser u, long id) {
        Homework h = find(id);
        if (!access.teachesClassroom(u, h.getClassroomId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return h;
    }

    private List<User> activeStudents(long classroomId) {
        List<Long> ids = students.findByClassroomId(classroomId).stream().map(StudentProfile::getUserId).toList();
        return users.findAllById(ids).stream().filter(User::isActive)
                .sorted(Comparator.comparing(User::getFullName)).toList();
    }

    private String nameOf(long studentId) {
        return users.findById(studentId).map(User::getFullName).orElse("طالب");
    }

    private int notifyParentsOf(long studentId, String body) {
        int sent = 0;
        for (ParentLink l : links.findByStudentId(studentId)) {
            notifications.send(l.getParentId(), body);
            sent++;
        }
        return sent;
    }

    private static String gradeLabel(HomeworkGrade g) {
        return switch (g) {
            case EXCELLENT -> "ممتاز";
            case GOOD -> "جيد";
            case NEEDS_WORK -> "يحتاج تحسين";
        };
    }

    // ---------- المعلم: النشر والتعديل والحذف ----------

    /** ينشر الواجب ويُشعِر أولياء أمور طلاب الفصل (إشعار واحد لكل ولي أمر). */
    @Transactional
    public Long create(AuthUser u, long classroomId, HomeworkRequest r) {
        if (!access.teachesClassroom(u, classroomId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        Homework h = new Homework();
        h.setClassroomId(classroomId);
        h.setTitle(r.title().trim());
        h.setDetails(r.details() == null || r.details().isBlank() ? null : r.details().trim());
        h.setDueAt(endOfDay(r.dueDate()));
        h.setCreatedBy(u.id());
        Long id = homework.save(h).getId();

        Set<Long> parentIds = new HashSet<>();
        for (User s : activeStudents(classroomId))
            links.findByStudentId(s.getId()).forEach(l -> parentIds.add(l.getParentId()));
        String body = "واجب جديد: " + h.getTitle() + "، موعد التسليم " + r.dueDate();
        parentIds.forEach(p -> notifications.send(p, body));
        return id;
    }

    @Transactional
    public void update(AuthUser u, long id, HomeworkRequest r) {
        Homework h = owned(u, id);
        h.setTitle(r.title().trim());
        h.setDetails(r.details() == null || r.details().isBlank() ? null : r.details().trim());
        h.setDueAt(endOfDay(r.dueDate()));
        homework.save(h);
    }

    @Transactional
    public void delete(AuthUser u, long id) {
        Homework h = owned(u, id);
        reminders.deleteByHomeworkId(id);
        submissions.deleteByHomeworkId(id);
        homework.delete(h);
    }

    // ---------- المعلم: القوائم ----------

    @Transactional(readOnly = true)
    public List<HomeworkItem> list(AuthUser u, long classroomId) {
        if (!access.teachesClassroom(u, classroomId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        int total = activeStudents(classroomId).size();
        return homework.findByClassroomIdOrderByDueAtDesc(classroomId).stream()
                .map(h -> new HomeworkItem(h.getId(), h.getTitle(), h.getDetails(), dayOf(h.getDueAt()), overdue(h),
                        (int) submissions.countByHomeworkIdAndStatusIn(h.getId(), DONE), total))
                .toList();
    }

    @Transactional(readOnly = true)
    public Detail detail(AuthUser u, long id) {
        Homework h = owned(u, id);
        Map<Long, HomeworkSubmission> byStudent = submissions.findByHomeworkId(id).stream()
                .collect(Collectors.toMap(HomeworkSubmission::getStudentId, Function.identity()));
        Set<Long> reminded = reminders.findByHomeworkId(id).stream().map(HomeworkReminder::getStudentId).collect(Collectors.toSet());
        List<Row> rows = activeStudents(h.getClassroomId()).stream().map(s -> {
            HomeworkSubmission sub = byStudent.get(s.getId());
            return new Row(s.getId(), s.getFullName(), sub == null ? null : sub.getStatus(),
                    sub == null ? null : sub.getGrade(), sub == null ? null : sub.getFeedback(), reminded.contains(s.getId()));
        }).toList();
        return new Detail(h.getId(), h.getClassroomId(), h.getTitle(), h.getDetails(), dayOf(h.getDueAt()), overdue(h), rows);
    }

    // ---------- المعلم: حالات التسليم والتقييم ----------

    /**
     * يحفظ حالات الطلاب. status فارغ = لم يُسلَّم (يُحذف الصف).
     * يُشعَر ولي الأمر فقط عند: طلب إعادة، أو تقييم جديد، أو ملاحظة جديدة (لا عند إعادة حفظ نفس القيم).
     */
    @Transactional
    public SaveResult save(AuthUser u, long id, SaveRequest r) {
        Homework h = owned(u, id);
        int notified = 0;
        for (Entry e : r.entries()) {
            if (!students.existsByUserIdAndClassroomId(e.studentId(), h.getClassroomId()))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "الطالب " + e.studentId() + " ليس في هذا الفصل");
            var existing = submissions.findByHomeworkIdAndStudentId(id, e.studentId());
            if (e.status() == null) {
                existing.ifPresent(submissions::delete);
                continue;
            }
            HomeworkSubmission s = existing.orElseGet(HomeworkSubmission::new);
            HomeworkStatus oldStatus = s.getStatus();
            HomeworkGrade oldGrade = s.getGrade();
            String oldFeedback = s.getFeedback();

            String feedback = e.feedback() == null || e.feedback().isBlank() ? null : e.feedback().trim();
            s.setHomeworkId(id);
            s.setStudentId(e.studentId());
            s.setStatus(e.status());
            s.setGrade(e.grade());
            s.setFeedback(feedback);
            s.setGradedAt(e.grade() != null || feedback != null ? OffsetDateTime.now() : null);
            submissions.save(s);

            boolean redoNow = e.status() == HomeworkStatus.REDO && oldStatus != HomeworkStatus.REDO;
            boolean gradeChanged = e.grade() != null && e.grade() != oldGrade;
            boolean feedbackChanged = feedback != null && !feedback.equals(oldFeedback);
            String who = nameOf(e.studentId());
            if (redoNow) {
                notified += notifyParentsOf(e.studentId(), "طُلب من " + who + " إعادة واجب " + h.getTitle()
                        + (feedback == null ? "" : ": " + feedback));
            } else if (gradeChanged) {
                notified += notifyParentsOf(e.studentId(), "تقييم واجب " + h.getTitle() + " لـ " + who + ": "
                        + gradeLabel(e.grade()) + (feedback == null ? "" : ". " + feedback));
            } else if (feedbackChanged) {
                notified += notifyParentsOf(e.studentId(), "ملاحظة المعلم على واجب " + h.getTitle() + " لـ " + who + ": " + feedback);
            }
        }
        return new SaveResult(r.entries().size(), notified);
    }

    /** "ذكّر ولي الأمر": مرة واحدة لكل طالب في كل واجب، ولمن لم يسلّم أو مطلوب منه إعادة فقط. */
    @Transactional
    public RemindResult remind(AuthUser u, long id, RemindRequest r) {
        Homework h = owned(u, id);
        int sent = 0, skipped = 0;
        for (Long studentId : r.studentIds().stream().distinct().toList()) {
            if (!students.existsByUserIdAndClassroomId(studentId, h.getClassroomId()))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "الطالب " + studentId + " ليس في هذا الفصل");
            var status = submissions.findByHomeworkIdAndStudentId(id, studentId).map(HomeworkSubmission::getStatus);
            boolean needsIt = status.isEmpty() || status.get() == HomeworkStatus.REDO;
            if (!needsIt || reminders.existsByHomeworkIdAndStudentId(id, studentId)) {
                skipped++;
                continue;
            }
            HomeworkReminder rem = new HomeworkReminder();
            rem.setHomeworkId(id);
            rem.setStudentId(studentId);
            reminders.save(rem);
            notifyParentsOf(studentId, "تذكير: واجب " + h.getTitle() + " لـ " + nameOf(studentId)
                    + " موعده " + dayOf(h.getDueAt()) + " ولم يُسلَّم بعد");
            sent++;
        }
        return new RemindResult(sent, skipped);
    }

    // ---------- الطالب وولي الأمر ----------

    @Transactional(readOnly = true)
    public List<StudentHomework> forStudent(AuthUser u, long studentId) {
        if (!access.canViewStudent(u, studentId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        StudentProfile profile = students.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "الطالب غير مسجل في فصل"));
        List<Homework> list = homework.findTop50ByClassroomIdOrderByDueAtDesc(profile.getClassroomId());
        Map<Long, HomeworkSubmission> mine = submissions
                .findByStudentIdAndHomeworkIdIn(studentId, list.stream().map(Homework::getId).toList()).stream()
                .collect(Collectors.toMap(HomeworkSubmission::getHomeworkId, Function.identity()));
        return list.stream().map(h -> {
            HomeworkSubmission s = mine.get(h.getId());
            return new StudentHomework(h.getId(), h.getTitle(), h.getDetails(), dayOf(h.getDueAt()), overdue(h),
                    s == null ? null : s.getStatus(), s == null ? null : s.getGrade(), s == null ? null : s.getFeedback());
        }).toList();
    }

    // ---------- اقتراح تقييم الواجب الشهري ----------

    @Transactional(readOnly = true)
    public List<SummaryRow> summary(AuthUser u, long classroomId, String month) {
        if (!access.teachesClassroom(u, classroomId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        LocalDate start = RatingService.monthStart(month);
        List<Homework> dueInMonth = homework.findByClassroomIdAndDueAtGreaterThanEqualAndDueAtLessThan(
                classroomId, start.atStartOfDay(ZONE).toOffsetDateTime(), start.plusMonths(1).atStartOfDay(ZONE).toOffsetDateTime());
        List<Long> ids = dueInMonth.stream().map(Homework::getId).toList();
        Map<Long, Long> doneByStudent = ids.isEmpty() ? Map.of() : submissions.findByHomeworkIdIn(ids).stream()
                .filter(s -> DONE.contains(s.getStatus()))
                .collect(Collectors.groupingBy(HomeworkSubmission::getStudentId, Collectors.counting()));
        return activeStudents(classroomId).stream().map(s -> {
            int done = doneByStudent.getOrDefault(s.getId(), 0L).intValue();
            return new SummaryRow(s.getId(), s.getFullName(), done, ids.size(), HomeworkSuggestion.stars(done, ids.size()));
        }).toList();
    }
}
