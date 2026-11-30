package com.nebras.classroom;

/** عنصر في قائمة الفصول: اسم الفصل ومعلمه وعدد طلابه. */
public record ClassroomSummary(Long id, String name, Long teacherId, String teacherName, long studentCount) {}
