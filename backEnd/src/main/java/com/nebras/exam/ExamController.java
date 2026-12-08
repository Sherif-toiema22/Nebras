package com.nebras.exam;

import com.nebras.exam.ExamDtos.*;
import com.nebras.security.AuthUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class ExamController {
    private final ExamService service;

    public ExamController(ExamService service) { this.service = service; }

    // ---------- المعلم ----------

    @PostMapping("/classrooms/{id}/exams")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public IdResponse create(@PathVariable long id, @Valid @RequestBody ExamRequest r, @AuthenticationPrincipal AuthUser u) {
        return new IdResponse(service.create(u, id, r));
    }

    @GetMapping("/classrooms/{id}/exams")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public List<TeacherExamRow> list(@PathVariable long id, @AuthenticationPrincipal AuthUser u) {
        return service.listForTeacher(u, id);
    }

    @GetMapping("/exams/{id}")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public ExamDetail detail(@PathVariable long id, @AuthenticationPrincipal AuthUser u) { return service.detail(u, id); }

    @PutMapping("/exams/{id}")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable long id, @Valid @RequestBody ExamRequest r, @AuthenticationPrincipal AuthUser u) {
        service.update(u, id, r);
    }

    @DeleteMapping("/exams/{id}")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id, @AuthenticationPrincipal AuthUser u) { service.delete(u, id); }

    @GetMapping("/exams/{id}/results")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public Results results(@PathVariable long id, @AuthenticationPrincipal AuthUser u) { return service.results(u, id); }

    // ---------- الطالب ----------

    @PostMapping("/exams/{id}/start")
    @PreAuthorize("hasRole('STUDENT')")
    public StartView start(@PathVariable long id, @AuthenticationPrincipal AuthUser u) { return service.start(u, id); }

    @PutMapping("/attempts/{id}/answers")
    @PreAuthorize("hasRole('STUDENT')")
    public void answer(@PathVariable long id, @Valid @RequestBody AnswerRequest r, @AuthenticationPrincipal AuthUser u) {
        if (!service.answer(u, id, r)) throw new ResponseStatusException(HttpStatus.CONFLICT, "انتهى وقت الامتحان وسُلّمت إجاباتك");
    }

    @GetMapping("/exams/{id}/result")
    @PreAuthorize("hasRole('STUDENT')")
    public MyResult myResult(@PathVariable long id, @AuthenticationPrincipal AuthUser u) { return service.myResult(u, id); }

    // ---------- الطالب وولي الأمر ----------

    @GetMapping("/students/{id}/exams")
    public List<StudentExamRow> forStudent(@PathVariable long id, @AuthenticationPrincipal AuthUser u) {
        if (!service.canViewStudent(u, id)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return service.forStudent(id);
    }
}
