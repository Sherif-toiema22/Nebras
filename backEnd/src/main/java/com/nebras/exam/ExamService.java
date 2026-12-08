package com.nebras.exam;

import com.nebras.classroom.StudentRepository;
import com.nebras.exam.ExamDtos.*;
import com.nebras.question.Question;
import com.nebras.question.QuestionOption;
import com.nebras.question.QuestionOptionRepository;
import com.nebras.question.QuestionRepository;
import com.nebras.question.QuestionType;
import com.nebras.security.Access;
import com.nebras.security.AuthUser;
import com.nebras.user.User;
import com.nebras.user.UserRepository;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ExamService {
    static final int MAX_QUESTIONS = 50;

    private final ExamRepository exams;
    private final ExamQuestionRepository examQuestions;
    private final ExamAttemptRepository attempts;
    private final AttemptAnswerRepository answers;
    private final QuestionRepository questions;
    private final QuestionOptionRepository options;
    private final StudentRepository students;
    private final UserRepository users;
    private final Access access;

    public ExamService(ExamRepository exams, ExamQuestionRepository examQuestions, ExamAttemptRepository attempts,
                       AttemptAnswerRepository answers, QuestionRepository questions, QuestionOptionRepository options,
                       StudentRepository students, UserRepository users, Access access) {
        this.exams = exams; this.examQuestions = examQuestions; this.attempts = attempts; this.answers = answers;
        this.questions = questions; this.options = options; this.students = students; this.users = users; this.access = access;
    }

    // ---------- أدوات ----------

    /** حالة الامتحان الزمنية: قادم، مفتوح، أو مقفول. */
    static String statusOf(Exam e, OffsetDateTime now) {
        if (now.isBefore(e.getOpensAt())) return "UPCOMING";
        if (now.isBefore(e.getClosesAt())) return "OPEN";
        return "CLOSED";
    }

    /** آخر وقت للإجابة لمحاولة: مدة الحل من لحظة البدء، لكن لا بعد القفل. */
    static OffsetDateTime deadline(ExamAttempt a, Exam e) {
        OffsetDateTime byDuration = a.getStartedAt().plusMinutes(e.getDurationMin());
        return byDuration.isBefore(e.getClosesAt()) ? byDuration : e.getClosesAt();
    }

    private Exam find(long id) {
        return exams.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "الامتحان غير موجود"));
    }

    private Exam ownedExam(AuthUser u, long id) {
        Exam e = find(id);
        if (!access.teachesClassroom(u, e.getClassroomId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return e;
    }

    private static void validateTimes(OffsetDateTime opens, OffsetDateTime closes, int durationMin) {
        if (!closes.isAfter(opens))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "وقت القفل يجب أن يكون بعد وقت الفتح");
        if (closes.isBefore(opens.plusMinutes(durationMin)))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "نافذة الامتحان أقصر من مدة الحل");
    }

    /** الأسئلة لازم تكون من بنك المعلم نفسه، ومن نوع اختيار من متعدد، وبلا تكرار. */
    private List<Question> loadQuestions(long teacherId, List<Long> ids) {
        if (new HashSet<>(ids).size() != ids.size())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "لا يتكرر السؤال في الامتحان");
        Map<Long, Question> byId = questions.findAllById(ids).stream().collect(Collectors.toMap(Question::getId, q -> q));
        List<Question> result = new ArrayList<>();
        for (Long id : ids) {
            Question q = byId.get(id);
            if (q == null || !q.getOwnerId().equals(teacherId) || q.getType() != QuestionType.MCQ)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "سؤال غير متاح لك في بنكك");
            result.add(q);
        }
        return result;
    }

    private void saveQuestions(long examId, List<Long> ids) {
        for (int i = 0; i < ids.size(); i++) {
            ExamQuestion eq = new ExamQuestion();
            eq.setExamId(examId);
            eq.setQuestionId(ids.get(i));
            eq.setPosition(i + 1);
            examQuestions.save(eq);
        }
    }

    private Map<Long, List<QuestionOption>> optionsByQuestion(Collection<Long> questionIds) {
        if (questionIds.isEmpty()) return Map.of();
        return options.findByQuestionIdInOrderByIdAsc(questionIds).stream()
                .collect(Collectors.groupingBy(QuestionOption::getQuestionId));
    }

    private Long correctOptionOf(List<QuestionOption> list) {
        return list.stream().filter(QuestionOption::isCorrect).map(QuestionOption::getId).findFirst().orElse(null);
    }

    // ---------- المعلم: إنشاء وتعديل وحذف ----------

    @Transactional
    public Long create(AuthUser u, long classroomId, ExamRequest r) {
        if (!access.teachesClassroom(u, classroomId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        validateTimes(r.opensAt(), r.closesAt(), r.durationMinutes());
        loadQuestions(u.id(), r.questionIds());
        Exam e = new Exam();
        e.setClassroomId(classroomId);
        e.setTitle(r.title().trim());
        e.setOpensAt(r.opensAt());
        e.setClosesAt(r.closesAt());
        e.setDurationMin(r.durationMinutes());
        Long id = exams.save(e).getId();
        saveQuestions(id, r.questionIds());
        return id;
    }

    /** لا يُعدَّل امتحان بدأ فيه طالب (حفاظًا على نتائجه). */
    @Transactional
    public void update(AuthUser u, long id, ExamRequest r) {
        Exam e = ownedExam(u, id);
        if (attempts.countByExamId(id) > 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "بدأ طلاب هذا الامتحان، فلا يُعدَّل. يمكنك حذفه قبل بدء أي طالب فقط.");
        validateTimes(r.opensAt(), r.closesAt(), r.durationMinutes());
        loadQuestions(u.id(), r.questionIds());
        e.setTitle(r.title().trim());
        e.setOpensAt(r.opensAt());
        e.setClosesAt(r.closesAt());
        e.setDurationMin(r.durationMinutes());
        exams.save(e);
        examQuestions.deleteByExamId(id);
        examQuestions.flush();
        saveQuestions(id, r.questionIds());
    }

    @Transactional
    public void delete(AuthUser u, long id) {
        Exam e = ownedExam(u, id);
        if (attempts.countByExamId(id) > 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "بدأ طلاب هذا الامتحان، فلا يمكن حذفه.");
        examQuestions.deleteByExamId(id);
        examQuestions.flush();
        exams.delete(e);
    }

    @Transactional(readOnly = true)
    public ExamDetail detail(AuthUser u, long id) {
        Exam e = ownedExam(u, id);
        List<Long> ids = examQuestions.findByExamIdOrderByPositionAsc(id).stream().map(ExamQuestion::getQuestionId).toList();
        return new ExamDetail(e.getId(), e.getTitle(), e.getOpensAt(), e.getClosesAt(), e.getDurationMin(), ids,
                attempts.countByExamId(id) > 0);
    }

    @Transactional(readOnly = true)
    public List<TeacherExamRow> listForTeacher(AuthUser u, long classroomId) {
        if (!access.teachesClassroom(u, classroomId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        OffsetDateTime now = OffsetDateTime.now();
        return exams.findByClassroomIdOrderByOpensAtDesc(classroomId).stream().map(e -> {
            List<ExamAttempt> list = attempts.findByExamId(e.getId());
            return new TeacherExamRow(e.getId(), e.getTitle(), e.getOpensAt(), e.getClosesAt(), e.getDurationMin(),
                    statusOf(e, now), examQuestions.findByExamIdOrderByPositionAsc(e.getId()).size(), list.size(),
                    list.stream().filter(a -> a.getSubmittedAt() != null).count());
        }).toList();
    }

    // ---------- الطالب: البدء والإجابة والتسليم ----------

    /** يبدأ الامتحان أو يستأنفه. إن انتهت المدة تُغلق المحاولة بما أُجيب. */
    @Transactional
    public StartView start(AuthUser u, long examId) {
        Exam e = find(examId);
        if (!students.existsByUserIdAndClassroomId(u.id(), e.getClassroomId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        OffsetDateTime now = OffsetDateTime.now();
        ExamAttempt a = attempts.findByExamIdAndStudentId(examId, u.id()).orElse(null);
        if (a != null && a.getSubmittedAt() == null && !now.isBefore(deadline(a, e))) finalizeAttempt(a, e, now);
        if (a == null) {
            if (!"OPEN".equals(statusOf(e, now))) throw new ResponseStatusException(HttpStatus.CONFLICT, "الامتحان غير مفتوح الآن");
            a = new ExamAttempt();
            a.setExamId(examId);
            a.setStudentId(u.id());
            a.setStartedAt(now);
            a = attempts.save(a);
        }
        return view(a, e);
    }

    private StartView view(ExamAttempt a, Exam e) {
        if (a.getSubmittedAt() != null)
            return new StartView(a.getId(), e.getTitle(), null, true, List.of(), List.of());
        List<ExamQuestion> eqs = examQuestions.findByExamIdOrderByPositionAsc(e.getId());
        Map<Long, Question> qmap = questions.findAllById(eqs.stream().map(ExamQuestion::getQuestionId).toList())
                .stream().collect(Collectors.toMap(Question::getId, q -> q));
        Map<Long, List<QuestionOption>> opts = optionsByQuestion(qmap.keySet());
        // الإجابة الصحيحة لا تُرسَل للطالب أبدًا أثناء الامتحان
        List<QuestionForStudent> questionsOut = eqs.stream().map(eq -> {
            Question q = qmap.get(eq.getQuestionId());
            return new QuestionForStudent(q.getId(), eq.getPosition(), q.getBody(), q.getMaxScore(),
                    opts.getOrDefault(q.getId(), List.of()).stream().map(o -> new OptionForStudent(o.getId(), o.getText())).toList());
        }).toList();
        List<SavedAnswer> saved = answers.findByAttemptId(a.getId()).stream()
                .map(x -> new SavedAnswer(x.getQuestionId(), x.getOptionId())).toList();
        return new StartView(a.getId(), e.getTitle(), deadline(a, e), false, questionsOut, saved);
    }

    /**
     * يحفظ الإجابات (تلقائيًا أثناء الحل)، أو يسلّم إن كان submit = true.
     * يرجع false إن انتهى الوقت: تُغلق المحاولة بما أُجيب، والمستدعي يردّ 409.
     */
    @Transactional
    public boolean answer(AuthUser u, long attemptId, AnswerRequest r) {
        ExamAttempt a = attempts.findById(attemptId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "المحاولة غير موجودة"));
        if (!a.getStudentId().equals(u.id())) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "المحاولة غير موجودة");
        if (a.getSubmittedAt() != null) throw new ResponseStatusException(HttpStatus.CONFLICT, "تم تسليم الامتحان");
        Exam e = find(a.getExamId());
        OffsetDateTime now = OffsetDateTime.now();
        if (now.isAfter(deadline(a, e))) {
            finalizeAttempt(a, e, now);
            return false;
        }
        List<Long> examQs = examQuestions.findByExamIdOrderByPositionAsc(e.getId()).stream().map(ExamQuestion::getQuestionId).toList();
        Map<Long, List<QuestionOption>> opts = optionsByQuestion(examQs);
        for (AnswerEntry entry : r.answers()) {
            if (!examQs.contains(entry.questionId()))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "سؤال ليس في هذا الامتحان");
            if (entry.optionId() != null && opts.getOrDefault(entry.questionId(), List.of()).stream()
                    .noneMatch(o -> o.getId().equals(entry.optionId())))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "اختيار لا يتبع هذا السؤال");
        }
        answers.deleteByAttemptId(a.getId());
        answers.flush();
        Map<Long, Long> chosen = new HashMap<>();
        r.answers().stream().filter(x -> x.optionId() != null).forEach(x -> chosen.put(x.questionId(), x.optionId()));
        for (Map.Entry<Long, Long> c : chosen.entrySet()) {
            AttemptAnswer aa = new AttemptAnswer();
            aa.setAttemptId(a.getId());
            aa.setQuestionId(c.getKey());
            aa.setOptionId(c.getValue());
            answers.save(aa);
        }
        if (r.submit()) finalizeAttempt(a, e, now);
        return true;
    }

    /** يصحّح المحاولة من الإجابات المحفوظة ويقفلها. */
    private void finalizeAttempt(ExamAttempt a, Exam e, OffsetDateTime now) {
        List<ExamQuestion> eqs = examQuestions.findByExamIdOrderByPositionAsc(e.getId());
        List<Long> qids = eqs.stream().map(ExamQuestion::getQuestionId).toList();
        Map<Long, BigDecimal> max = questions.findAllById(qids).stream()
                .collect(Collectors.toMap(Question::getId, Question::getMaxScore));
        Map<Long, List<QuestionOption>> opts = optionsByQuestion(qids);
        Map<Long, Long> chosen = answers.findByAttemptId(a.getId()).stream()
                .filter(x -> x.getOptionId() != null)
                .collect(Collectors.toMap(AttemptAnswer::getQuestionId, AttemptAnswer::getOptionId, (x, y) -> y));
        answers.deleteByAttemptId(a.getId());
        answers.flush();
        BigDecimal total = BigDecimal.ZERO;
        for (Long qid : qids) {
            BigDecimal s = ExamScoring.questionScore(max.get(qid), chosen.get(qid), correctOptionOf(opts.getOrDefault(qid, List.of())));
            total = total.add(s);
            if (chosen.containsKey(qid)) {
                AttemptAnswer aa = new AttemptAnswer();
                aa.setAttemptId(a.getId());
                aa.setQuestionId(qid);
                aa.setOptionId(chosen.get(qid));
                aa.setScore(s);
                answers.save(aa);
            }
        }
        a.setScore(total);
        a.setSubmittedAt(now);
        attempts.save(a);
    }

    // ---------- النتائج ----------

    /** نتيجة الطالب بعد التسليم. الإجابة الصحيحة والشرح بعد قفل الامتحان فقط. */
    @Transactional(readOnly = true)
    public MyResult myResult(AuthUser u, long examId) {
        Exam e = find(examId);
        if (!students.existsByUserIdAndClassroomId(u.id(), e.getClassroomId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        ExamAttempt a = attempts.findByExamIdAndStudentId(examId, u.id())
                .filter(x -> x.getSubmittedAt() != null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "لا توجد نتيجة بعد"));
        return buildResult(e, a, OffsetDateTime.now().isAfter(e.getClosesAt()));
    }

    private MyResult buildResult(Exam e, ExamAttempt a, boolean closed) {
        List<ExamQuestion> eqs = examQuestions.findByExamIdOrderByPositionAsc(e.getId());
        List<Long> qids = eqs.stream().map(ExamQuestion::getQuestionId).toList();
        Map<Long, Question> qmap = questions.findAllById(qids).stream().collect(Collectors.toMap(Question::getId, q -> q));
        Map<Long, List<QuestionOption>> opts = optionsByQuestion(qids);
        Map<Long, AttemptAnswer> given = answers.findByAttemptId(a.getId()).stream()
                .collect(Collectors.toMap(AttemptAnswer::getQuestionId, x -> x, (x, y) -> y));
        BigDecimal maxTotal = BigDecimal.ZERO;
        List<QuestionResult> out = new ArrayList<>();
        for (ExamQuestion eq : eqs) {
            Question q = qmap.get(eq.getQuestionId());
            List<QuestionOption> list = opts.getOrDefault(q.getId(), List.of());
            Long correctId = correctOptionOf(list);
            Long chosenId = given.containsKey(q.getId()) ? given.get(q.getId()).getOptionId() : null;
            String chosenText = list.stream().filter(o -> o.getId().equals(chosenId)).map(QuestionOption::getText).findFirst().orElse(null);
            String correctText = list.stream().filter(o -> o.getId().equals(correctId)).map(QuestionOption::getText).findFirst().orElse(null);
            maxTotal = maxTotal.add(q.getMaxScore());
            out.add(new QuestionResult(q.getId(), eq.getPosition(), q.getBody(), q.getMaxScore(),
                    ExamScoring.questionScore(q.getMaxScore(), chosenId, correctId),
                    chosenId, chosenText,
                    chosenId == null ? null : chosenId.equals(correctId),
                    closed ? correctText : null,
                    closed ? q.getExplanation() : null));
        }
        return new MyResult(e.getId(), e.getTitle(), closed, a.getScore(), maxTotal, out);
    }

    @Transactional(readOnly = true)
    public Results results(AuthUser u, long examId) {
        Exam e = ownedExam(u, examId);
        List<ExamAttempt> list = attempts.findByExamId(examId);
        Map<Long, ExamAttempt> byStudent = list.stream().collect(Collectors.toMap(ExamAttempt::getStudentId, x -> x));
        List<Long> studentIds = students.findByClassroomId(e.getClassroomId()).stream().map(s -> s.getUserId()).toList();
        Map<Long, String> names = users.findAllById(studentIds).stream().collect(Collectors.toMap(User::getId, User::getFullName));
        List<StudentRow> rows = studentIds.stream()
                .map(id -> {
                    ExamAttempt a = byStudent.get(id);
                    String state = a == null ? "NOT_STARTED" : a.getSubmittedAt() == null ? "IN_PROGRESS" : "SUBMITTED";
                    return new StudentRow(id, names.getOrDefault(id, ""), state, a == null ? null : a.getScore());
                })
                .sorted(Comparator.comparing(StudentRow::fullName)).toList();

        List<Long> submittedIds = list.stream().filter(a -> a.getSubmittedAt() != null).map(ExamAttempt::getId).toList();
        List<AttemptAnswer> given = submittedIds.isEmpty() ? List.of() : answers.findByAttemptIdIn(submittedIds);
        List<ExamQuestion> eqs = examQuestions.findByExamIdOrderByPositionAsc(examId);
        List<Long> qids = eqs.stream().map(ExamQuestion::getQuestionId).toList();
        Map<Long, Question> qmap = qids.isEmpty() ? Map.of() : questions.findAllById(qids).stream().collect(Collectors.toMap(Question::getId, q -> q));
        Map<Long, List<QuestionOption>> opts = optionsByQuestion(qids);
        List<QuestionStat> stats = eqs.stream().map(eq -> {
            long answered = given.stream().filter(x -> x.getQuestionId().equals(eq.getQuestionId()) && x.getOptionId() != null).count();
            long correct = given.stream().filter(x -> x.getQuestionId().equals(eq.getQuestionId()) && x.getOptionId() != null
                    && x.getOptionId().equals(correctOptionOf(opts.getOrDefault(eq.getQuestionId(), List.of())))).count();
            int percent = submittedIds.isEmpty() ? 0 : (int) (correct * 100 / submittedIds.size());
            return new QuestionStat(eq.getQuestionId(), eq.getPosition(), qmap.get(eq.getQuestionId()).getBody(), answered, correct, percent);
        }).toList();
        String status = statusOf(e, OffsetDateTime.now());
        return new Results(e.getId(), e.getTitle(), status, rows, stats);
    }

    /** امتحانات طالب (للطالب وولي أمره): الحالة ودرجته بعد التسليم، بدون أي إجابة صحيحة. */
    @Transactional(readOnly = true)
    public List<StudentExamRow> forStudent(long studentId) {
        var profile = students.findById(studentId).orElse(null);
        if (profile == null) return List.of();
        OffsetDateTime now = OffsetDateTime.now();
        List<Exam> list = exams.findByClassroomIdOrderByOpensAtDesc(profile.getClassroomId());
        Map<Long, ExamAttempt> mine = attempts.findByStudentIdAndExamIdIn(studentId, list.stream().map(Exam::getId).toList())
                .stream().collect(Collectors.toMap(ExamAttempt::getExamId, x -> x));
        return list.stream().map(e -> {
            ExamAttempt a = mine.get(e.getId());
            String myState = a == null ? "NOT_STARTED" : a.getSubmittedAt() == null ? "IN_PROGRESS" : "SUBMITTED";
            BigDecimal max = examQuestions.findByExamIdOrderByPositionAsc(e.getId()).stream()
                    .map(eq -> questions.findById(eq.getQuestionId()).map(Question::getMaxScore).orElse(BigDecimal.ZERO))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            boolean submitted = a != null && a.getSubmittedAt() != null;
            return new StudentExamRow(e.getId(), e.getTitle(), e.getOpensAt(), e.getClosesAt(), e.getDurationMin(),
                    statusOf(e, now), myState, submitted ? a.getScore() : null, max);
        }).toList();
    }

    /** يستخدم قواعد الوصول الموحّدة: الطالب نفسه، ولي أمره، معلمه، أو المدير. */
    public boolean canViewStudent(AuthUser u, long studentId) {
        return access.canViewStudent(u, studentId);
    }
}
