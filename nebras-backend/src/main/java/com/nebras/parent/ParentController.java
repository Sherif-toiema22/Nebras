package com.nebras.parent;

import com.nebras.security.AuthUser;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/parent")
public class ParentController {
    private final ParentService service;

    public ParentController(ParentService service) { this.service = service; }

    @GetMapping("/children")
    @PreAuthorize("hasRole('PARENT')")
    public List<ChildSummary> children(@AuthenticationPrincipal AuthUser u) { return service.children(u.id()); }
}
