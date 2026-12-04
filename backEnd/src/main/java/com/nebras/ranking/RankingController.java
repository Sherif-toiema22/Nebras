package com.nebras.ranking;

import com.nebras.ranking.RankingDtos.*;
import com.nebras.security.AuthUser;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class RankingController {
    private final RankingService service;

    public RankingController(RankingService service) { this.service = service; }

    @GetMapping("/classrooms/{id}/top")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public ClassroomTop classroom(@PathVariable long id, @RequestParam String month, @AuthenticationPrincipal AuthUser u) {
        return service.classroomTop(u, id, month);
    }

    @GetMapping("/students/{id}/top")
    public StudentTop student(@PathVariable long id, @RequestParam String month, @AuthenticationPrincipal AuthUser u) {
        return service.studentTop(u, id, month);
    }
}
