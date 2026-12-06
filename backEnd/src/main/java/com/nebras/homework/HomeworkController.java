package com.nebras.homework;

import com.nebras.homework.HomeworkDtos.*;
import com.nebras.security.AuthUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class HomeworkController {
    private final HomeworkService service;

    public HomeworkController(HomeworkService service) { this.service = service; }

    @PostMapping("/classrooms/{id}/homework")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public IdResponse create(@PathVariable long id, @Valid @RequestBody HomeworkRequest r, @AuthenticationPrincipal AuthUser u) {
        return new IdResponse(service.create(u, id, r));
    }

    @GetMapping("/classrooms/{id}/homework")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public List<HomeworkItem> list(@PathVariable long id, @AuthenticationPrincipal AuthUser u) {
        return service.list(u, id);
    }

    @GetMapping("/classrooms/{id}/homework-summary")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public List<SummaryRow> summary(@PathVariable long id, @RequestParam String month, @AuthenticationPrincipal AuthUser u) {
        return service.summary(u, id, month);
    }

    @GetMapping("/homework/{id}")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public Detail detail(@PathVariable long id, @AuthenticationPrincipal AuthUser u) {
        return service.detail(u, id);
    }

    @PutMapping("/homework/{id}")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable long id, @Valid @RequestBody HomeworkRequest r, @AuthenticationPrincipal AuthUser u) {
        service.update(u, id, r);
    }

    @DeleteMapping("/homework/{id}")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id, @AuthenticationPrincipal AuthUser u) {
        service.delete(u, id);
    }

    @PutMapping("/homework/{id}/submissions")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public SaveResult save(@PathVariable long id, @Valid @RequestBody SaveRequest r, @AuthenticationPrincipal AuthUser u) {
        return service.save(u, id, r);
    }

    @PostMapping("/homework/{id}/remind")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public RemindResult remind(@PathVariable long id, @Valid @RequestBody RemindRequest r, @AuthenticationPrincipal AuthUser u) {
        return service.remind(u, id, r);
    }

    @GetMapping("/students/{id}/homework")
    public List<StudentHomework> forStudent(@PathVariable long id, @AuthenticationPrincipal AuthUser u) {
        return service.forStudent(u, id);
    }
}
