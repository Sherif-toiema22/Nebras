package com.nebras.admin;

import com.nebras.admin.AdminDtos.*;
import com.nebras.parent.ChildSummary;
import com.nebras.security.AuthUser;
import com.nebras.user.Role;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final AdminService service;

    public AdminController(AdminService service) { this.service = service; }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public IdResponse createUser(@Valid @RequestBody NewUser r) { return new IdResponse(service.createUser(r)); }

    @GetMapping("/users")
    public List<UserSummary> listUsers(@RequestParam Role role) { return service.listUsers(role); }

    @PutMapping("/users/{id}")
    public UserSummary updateUser(@PathVariable long id, @Valid @RequestBody UpdateUser r) {
        return service.updateUser(id, r);
    }

    @PutMapping("/users/{id}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@PathVariable long id, @Valid @RequestBody ResetPassword r) {
        service.resetPassword(id, r);
    }

    @PutMapping("/users/{id}/active")
    public UserSummary setActive(@PathVariable long id, @Valid @RequestBody SetActive r,
                                 @AuthenticationPrincipal AuthUser admin) {
        return service.setActive(id, r.active(), admin.id());
    }

    @DeleteMapping("/users/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@PathVariable long id, @AuthenticationPrincipal AuthUser admin) {
        service.deleteUser(id, admin.id());
    }

    @PutMapping("/classrooms/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateClassroom(@PathVariable long id, @Valid @RequestBody UpdateClassroom r) {
        service.updateClassroom(id, r);
    }

    @DeleteMapping("/classrooms/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteClassroom(@PathVariable long id) { service.deleteClassroom(id); }

    @GetMapping("/students/{id}/parents")
    public List<ParentOfStudent> parentsOf(@PathVariable long id) { return service.parentsOf(id); }

    @GetMapping("/parents/{id}/children")
    public List<ChildSummary> childrenOf(@PathVariable long id) { return service.childrenOf(id); }

    @DeleteMapping("/parent-links/{parentId}/{studentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlink(@PathVariable long parentId, @PathVariable long studentId) {
        service.unlinkParent(parentId, studentId);
    }

    @PostMapping("/classrooms")
    @ResponseStatus(HttpStatus.CREATED)
    public IdResponse createClassroom(@Valid @RequestBody NewClassroom r) {
        return new IdResponse(service.createClassroom(r));
    }

    @PostMapping("/classrooms/{id}/students")
    @ResponseStatus(HttpStatus.CREATED)
    public void addStudent(@PathVariable long id, @Valid @RequestBody AddStudent r) {
        service.addStudent(id, r.studentId());
    }

    @PostMapping("/parent-links")
    @ResponseStatus(HttpStatus.CREATED)
    public void link(@Valid @RequestBody LinkParent r) { service.linkParent(r.parentId(), r.studentId()); }
}
