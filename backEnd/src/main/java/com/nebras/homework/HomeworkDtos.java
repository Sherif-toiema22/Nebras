package com.nebras.homework;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public final class HomeworkDtos {
    private HomeworkDtos() {}

    /** نشر واجب أو تعديله. */
    public record HomeworkRequest(@NotBlank @Size(max = 150) String title,
                                  @Size(max = 2000) String details,
                                  @NotNull LocalDate dueDate) {}

    public record IdResponse(Long id) {}

    /** عنصر في قائمة واجبات الفصل (للمعلم). */
    public record HomeworkItem(Long id, String title, String details, LocalDate dueDate, boolean overdue,
                               int submittedCount, int totalStudents) {}

    public record Row(Long studentId, String fullName, HomeworkStatus status, HomeworkGrade grade,
                      String feedback, boolean reminded) {}

    public record Detail(Long id, Long classroomId, String title, String details, LocalDate dueDate,
                         boolean overdue, List<Row> rows) {}

    /** status فارغ = لم يُسلَّم (يُحذف الصف). */
    public record Entry(@NotNull Long studentId, HomeworkStatus status, HomeworkGrade grade,
                        @Size(max = 300) String feedback) {}

    public record SaveRequest(@NotEmpty List<@Valid Entry> entries) {}

    public record SaveResult(int saved, int parentsNotified) {}

    public record RemindRequest(@NotEmpty List<Long> studentIds) {}

    public record RemindResult(int sent, int skipped) {}

    /** ما يراه الطالب وولي أمره عن واجب. */
    public record StudentHomework(Long id, String title, String details, LocalDate dueDate, boolean overdue,
                                  HomeworkStatus status, HomeworkGrade grade, String feedback) {}

    /** لمساعدة المعلم في تقييم معيار الواجب الشهري. */
    public record SummaryRow(Long studentId, String fullName, int submitted, int total, Integer suggestedStars) {}
}
