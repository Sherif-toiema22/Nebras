package com.nebras.parent;

import com.nebras.classroom.Classroom;
import com.nebras.classroom.ClassroomRepository;
import com.nebras.classroom.ParentLink;
import com.nebras.classroom.ParentLinkRepository;
import com.nebras.classroom.StudentProfile;
import com.nebras.classroom.StudentRepository;
import com.nebras.user.User;
import com.nebras.user.UserRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ParentService {
    private final ParentLinkRepository links;
    private final UserRepository users;
    private final StudentRepository students;
    private final ClassroomRepository classrooms;

    public ParentService(ParentLinkRepository links, UserRepository users, StudentRepository students,
                         ClassroomRepository classrooms) {
        this.links = links; this.users = users; this.students = students; this.classrooms = classrooms;
    }

    /** أبناء ولي الأمر المربوطون بحسابه فقط. */
    @Transactional(readOnly = true)
    public List<ChildSummary> children(long parentId) {
        List<Long> ids = links.findByParentId(parentId).stream().map(ParentLink::getStudentId).toList();
        if (ids.isEmpty()) return List.of();

        Map<Long, User> byId = users.findAllById(ids).stream().collect(Collectors.toMap(User::getId, Function.identity()));
        Map<Long, StudentProfile> profiles = students.findAllById(ids).stream()
                .collect(Collectors.toMap(StudentProfile::getUserId, Function.identity()));
        Map<Long, String> classNames = classrooms
                .findAllById(profiles.values().stream().map(StudentProfile::getClassroomId).distinct().toList())
                .stream().collect(Collectors.toMap(Classroom::getId, Classroom::getName));

        return ids.stream()
                .filter(byId::containsKey)
                .map(id -> {
                    StudentProfile p = profiles.get(id);
                    Long classroomId = p == null ? null : p.getClassroomId();
                    return new ChildSummary(id, byId.get(id).getFullName(), classroomId,
                            classroomId == null ? null : classNames.get(classroomId));
                })
                .sorted(Comparator.comparing(ChildSummary::fullName))
                .toList();
    }
}
