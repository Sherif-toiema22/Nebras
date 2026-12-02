package com.nebras.rating;

import com.nebras.rating.RatingDtos.*;
import com.nebras.security.AuthUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class RatingController {
    private final RatingService service;

    public RatingController(RatingService service) { this.service = service; }

    @GetMapping("/classrooms/{id}/ratings")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public List<RatingRow> sheet(@PathVariable long id, @RequestParam String month, @AuthenticationPrincipal AuthUser u) {
        return service.sheet(u, id, month);
    }

    @PutMapping("/ratings")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public SaveResult save(@Valid @RequestBody SaveRequest r, @AuthenticationPrincipal AuthUser u) {
        return service.save(u, r);
    }

    @GetMapping("/students/{id}/ratings")
    public List<HistoryItem> history(@PathVariable long id, @AuthenticationPrincipal AuthUser u) {
        return service.history(u, id);
    }
}
