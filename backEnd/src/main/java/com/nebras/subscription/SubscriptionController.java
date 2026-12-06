package com.nebras.subscription;

import com.nebras.security.AuthUser;
import com.nebras.subscription.SubscriptionDtos.*;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class SubscriptionController {
    private final SubscriptionService service;

    public SubscriptionController(SubscriptionService service) { this.service = service; }

    @GetMapping("/classrooms/{id}/subscriptions")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public Sheet sheet(@PathVariable long id, @RequestParam String month, @AuthenticationPrincipal AuthUser u) {
        return service.sheet(u, id, month);
    }

    @PutMapping("/subscriptions")
    @PreAuthorize("hasAnyRole('TEACHER','ADMIN')")
    public SaveResult save(@Valid @RequestBody SaveRequest r, @AuthenticationPrincipal AuthUser u) {
        return service.save(u, r);
    }

    @GetMapping("/students/{id}/subscription")
    public StudentSubscription forStudent(@PathVariable long id, @RequestParam String month, @AuthenticationPrincipal AuthUser u) {
        return service.forStudent(u, id, month);
    }
}
