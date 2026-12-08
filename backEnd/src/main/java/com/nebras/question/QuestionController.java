package com.nebras.question;

import com.nebras.question.QuestionDtos.*;
import com.nebras.security.AuthUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/questions")
@PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
public class QuestionController {
    private final QuestionService service;

    public QuestionController(QuestionService service) { this.service = service; }

    @GetMapping
    public List<QuestionView> list(@RequestParam(required = false) String unit,
                                   @RequestParam(required = false) Integer difficulty,
                                   @RequestParam(required = false, name = "q") String text,
                                   @AuthenticationPrincipal AuthUser u) {
        return service.list(u, unit, difficulty, text);
    }

    @GetMapping("/units")
    public List<String> units(@AuthenticationPrincipal AuthUser u) { return service.units(u); }

    @GetMapping("/{id}")
    public QuestionView get(@PathVariable long id, @AuthenticationPrincipal AuthUser u) { return service.get(u, id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IdResponse create(@Valid @RequestBody QuestionRequest r, @AuthenticationPrincipal AuthUser u) {
        return new IdResponse(service.create(u, r));
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable long id, @Valid @RequestBody QuestionRequest r, @AuthenticationPrincipal AuthUser u) {
        service.update(u, id, r);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id, @AuthenticationPrincipal AuthUser u) { service.delete(u, id); }

    @PostMapping("/{id}/copy")
    @ResponseStatus(HttpStatus.CREATED)
    public IdResponse copy(@PathVariable long id, @AuthenticationPrincipal AuthUser u) {
        return new IdResponse(service.copy(u, id));
    }
}
