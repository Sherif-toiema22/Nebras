package com.nebras.admin;

import com.nebras.admin.AdminDtos.*;
import com.nebras.classroom.*;
import com.nebras.notification.NotificationRepository;
import com.nebras.parent.ChildSummary;
import com.nebras.parent.ParentService;
import com.nebras.user.Role;
import com.nebras.user.User;
import com.nebras.user.UserRepository;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminService {
    private final UserRepository users;
    private final ClassroomRepository classrooms;
    private final StudentRepository students;
    private final ParentLinkRepository links;
    private final NotificationRepository notifications;
    private final ParentService parentService;
    private final PasswordEncoder encoder;

    public AdminService(UserRepository users, ClassroomRepository classrooms, StudentRepository students,
                        ParentLinkRepository links, NotificationRepository notifications, ParentService parentService,
                        PasswordEncoder encoder) {
        this.users = users; this.classrooms = classrooms; this.students = students;
        this.links = links; this.notifications = notifications; this.parentService = parentService;
        this.encoder = encoder;
    }

    @Transactional
    public Long createUser(NewUser r) {
        String email = r.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "البريد مستخدم من قبل");
        User u = new User();
        u.setRole(r.role());
        u.setFullName(r.fullName());
        u.setEmail(email);
        u.setPhone(r.phone());
        u.setPasswordHash(encoder.encode(r.password()));
        return users.save(u).getId();
    }

    @Transactional(readOnly = true)
    public List<UserSummary> listUsers(Role role) {
        return users.findByRoleOrderByFullNameAsc(role).stream()
                .map(u -> new UserSummary(u.getId(), u.getRole(), u.getFullName(), u.getEmail(), u.getPhone(), u.isActive()))
                .toList();
    }

    @Transactional
    public Long createClassroom(NewClassroom r) {
        requireRole(r.teacherId(), Role.TEACHER);
        Classroom c = new Classroom();
        c.setName(r.name());
        c.setTeacherId(r.teacherId());
        return classrooms.save(c).getId();
    }

    @Transactional
    public void addStudent(long classroomId, long studentId) {
        if (!classrooms.existsById(classroomId))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "الفصل غير موجود");
        requireRole(studentId, Role.STUDENT);
        StudentProfile p = students.findById(studentId).orElseGet(StudentProfile::new);
        p.setUserId(studentId);
        p.setClassroomId(classroomId);
        students.save(p);
    }

    @Transactional
    public void linkParent(long parentId, long studentId) {
        requireRole(parentId, Role.PARENT);
        if (!students.existsById(studentId))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "الطالب غير مسجل في فصل");
        if (links.existsByParentIdAndStudentId(parentId, studentId)) return;
        ParentLink l = new ParentLink();
        l.setParentId(parentId);
        l.setStudentId(studentId);
        links.save(l);
    }

    // ---------- تعديل وحذف ----------

    private User findUser(long id) {
        return users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "المستخدم غير موجود"));
    }

    private static UserSummary summary(User u) {
        return new UserSummary(u.getId(), u.getRole(), u.getFullName(), u.getEmail(), u.getPhone(), u.isActive());
    }

    /** تعديل الاسم والبريد والهاتف. الدور لا يتغير أبدًا. */
    @Transactional
    public UserSummary updateUser(long id, UpdateUser r) {
        User u = findUser(id);
        String email = r.email().trim().toLowerCase();
        if (!email.equalsIgnoreCase(u.getEmail()) && users.existsByEmailIgnoreCase(email))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "البريد مستخدم من قبل");
        u.setFullName(r.fullName().trim());
        u.setEmail(email);
        u.setPhone(r.phone() == null || r.phone().isBlank() ? null : r.phone().trim());
        return summary(users.save(u));
    }

    @Transactional
    public void resetPassword(long id, ResetPassword r) {
        User u = findUser(id);
        u.setPasswordHash(encoder.encode(r.password()));
        users.save(u);
    }

    /** التعطيل يمنع الدخول فورًا (حتى بتوكن سابق) ويحفظ كل سجلات الشخص. */
    @Transactional
    public UserSummary setActive(long id, boolean active, long actingAdminId) {
        if (id == actingAdminId && !active)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "لا يمكنك تعطيل حسابك");
        User u = findUser(id);
        u.setActive(active);
        return summary(users.save(u));
    }

    /**
     * حذف نهائي. يُسمح فقط لمن لا سجلات مرتبطة به (حضور، تقييم، فصول).
     * غير ذلك = 409 والحل هو التعطيل. الإشعارات وروابط ولي الأمر تُحذف معه.
     */
    @Transactional
    public void deleteUser(long id, long actingAdminId) {
        User u = findUser(id);
        if (id == actingAdminId) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "لا يمكنك حذف حسابك");
        if (u.getRole() == Role.ADMIN) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "لا يمكن حذف حساب مدير");
        try {
            if (u.getRole() == Role.PARENT) links.deleteByParentId(id);
            if (u.getRole() == Role.STUDENT) {
                links.deleteByStudentId(id);
                students.deleteById(id);
            }
            notifications.deleteByUserId(id);
            users.delete(u);
            users.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "لا يمكن حذفه لوجود سجلات مرتبطة به (حضور أو تقييم أو فصول). عطّل الحساب بدلًا من الحذف.");
        }
    }

    @Transactional
    public void updateClassroom(long id, UpdateClassroom r) {
        Classroom c = classrooms.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "الفصل غير موجود"));
        requireRole(r.teacherId(), Role.TEACHER);
        c.setName(r.name().trim());
        c.setTeacherId(r.teacherId());
        classrooms.save(c);
    }

    /** لا يُحذف فصل فيه طلاب: انقل الطلاب أولًا حتى لا نفقد سجلاتهم. */
    @Transactional
    public void deleteClassroom(long id) {
        Classroom c = classrooms.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "الفصل غير موجود"));
        if (students.countByClassroomId(id) > 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "الفصل فيه طلاب. انقلهم إلى فصل آخر أولًا.");
        try {
            classrooms.delete(c);
            classrooms.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "لا يمكن حذف الفصل لوجود سجلات مرتبطة به.");
        }
    }

    @Transactional(readOnly = true)
    public List<ParentOfStudent> parentsOf(long studentId) {
        if (!students.existsById(studentId))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "الطالب غير موجود في أي فصل");
        List<Long> ids = links.findByStudentId(studentId).stream().map(ParentLink::getParentId).toList();
        return users.findAllById(ids).stream()
                .map(p -> new ParentOfStudent(p.getId(), p.getFullName(), p.getEmail()))
                .sorted(java.util.Comparator.comparing(ParentOfStudent::fullName))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ChildSummary> childrenOf(long parentId) {
        requireRole(parentId, Role.PARENT);
        return parentService.children(parentId);
    }

    @Transactional
    public void unlinkParent(long parentId, long studentId) {
        if (!links.existsByParentIdAndStudentId(parentId, studentId))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "الربط غير موجود");
        links.deleteById(new ParentLinkId(parentId, studentId));
    }

    private void requireRole(long userId, Role role) {
        users.findById(userId).filter(u -> u.getRole() == role).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.BAD_REQUEST, "المستخدم " + userId + " ليس بدور " + role));
    }
}
