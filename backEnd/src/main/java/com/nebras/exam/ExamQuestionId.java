package com.nebras.exam;

import java.io.Serializable;

public record ExamQuestionId(Long examId, Long questionId) implements Serializable {}
