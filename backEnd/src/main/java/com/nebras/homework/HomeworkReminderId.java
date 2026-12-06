package com.nebras.homework;

import java.io.Serializable;

public record HomeworkReminderId(Long homeworkId, Long studentId) implements Serializable {}
