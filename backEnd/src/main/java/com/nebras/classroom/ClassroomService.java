package com.nebras.classroom;

import com.nebras.security.AuthUser;
import com.nebras.user.User;
import com.nebras.user.UserRepository;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ClassroomService {
    private final ClassroomRepository classrooms;
    private final StudentRepository students;
    private final UserRepository users;

    public ClassroomService(ClassroomRepository classrooms, StudentRepository students, UserRepository users) {
        this.classrooms = classrooms; this.students = students; this.users = users;
    }

    /** المدير يرى كل الفصول، والمعلم فصوله فقط. */
    @Transactional(readOnly = true)
    public List<ClassroomSummary> listFor(AuthUser u) {
        List<Classroom> list = switch (u.role()) {
            case "ADMIN" -> classrooms.findAllByOrderByNameAsc();
            case "TEACHER" -> classrooms.findByTeacherIdOrderByNameAsc(u.id());
            default -> throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        };
        Map<Long, String> teacherNames = users
                .findAllById(list.stream().map(Classroom::getTeacherId).distinct().toList())
                .stream().collect(Collectors.toMap(User::getId, User::getFullName));
        return list.stream()
                .map(c -> new ClassroomSummary(c.getId(), c.getName(), c.getTeacherId(),
                        teacherNames.getOrDefault(c.getTeacherId(), ""), students.countByClassroomId(c.getId())))
                .toList();
    }
}
