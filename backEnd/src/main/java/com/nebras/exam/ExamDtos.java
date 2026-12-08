package com.nebras.exam;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public final class ExamDtos {
    private ExamDtos() {}

    public record ExamRequest(@NotBlank @Size(max = 150) String title,
                              @NotNull OffsetDateTime opensAt,
                              @NotNull OffsetDateTime closesAt,
                              @NotNull @Min(1) @Max(300) Integer durationMinutes,
                              @NotEmpty @Size(max = 50) List<Long> questionIds) {}

    public record IdResponse(Long id) {}

    /** تفاصيل امتحان للمعلم (ليُعدَّل). */
    public record ExamDetail(Long id, String title, OffsetDateTime opensAt, OffsetDateTime closesAt,
                             Integer durationMinutes, List<Long> questionIds, boolean hasAttempts) {}

    /** سطر في قائمة امتحانات الفصل (للمعلم). */
    public record TeacherExamRow(Long id, String title, OffsetDateTime opensAt, OffsetDateTime closesAt,
                                 Integer durationMinutes, String status, int questionCount, long attemptCount,
                                 long submittedCount) {}

    /** امتحان كما يراه الطالب أو ولي أمره. */
    public record StudentExamRow(Long id, String title, OffsetDateTime opensAt, OffsetDateTime closesAt,
                                 Integer durationMinutes, String status, String myState, BigDecimal myScore,
                                 BigDecimal maxScore) {}

    public record OptionForStudent(Long id, String text) {}

    public record QuestionForStudent(Long id, int position, String body, BigDecimal maxScore, List<OptionForStudent> options) {}

    public record SavedAnswer(Long questionId, Long optionId) {}

    /** بدء امتحان أو استئنافه. submitted = true يعني سُلّم، فلا أسئلة هنا. */
    public record StartView(Long attemptId, String title, OffsetDateTime deadline, boolean submitted,
                            List<QuestionForStudent> questions, List<SavedAnswer> answers) {}

    public record AnswerEntry(@NotNull Long questionId, Long optionId) {}

    public record AnswerRequest(@NotNull List<@Valid AnswerEntry> answers, boolean submit) {}

    /** نتيجة سؤال: الإجابة المختارة، والصحيحة والشرح يظهران بعد قفل الامتحان فقط. */
    public record QuestionResult(Long questionId, int position, String body, BigDecimal maxScore, BigDecimal score,
                                 Long chosenOptionId, String chosenText, Boolean correct,
                                 String correctText, String explanation) {}

    public record MyResult(Long examId, String title, boolean closed, BigDecimal score, BigDecimal maxScore,
                           List<QuestionResult> questions) {}

    /** نتيجة طالب في تقرير المعلم */
    public record StudentRow(Long studentId, String fullName, String state, BigDecimal score) {}

    public record QuestionStat(Long questionId, int position, String body, long answered, long correct, int correctPercent) {}

    public record Results(Long examId, String title, String status, List<StudentRow> students, List<QuestionStat> questions) {}
}
