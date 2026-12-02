package com.nebras.rating;

/** سطر في كشف تقييم الفصل: القيم فارغة لمن لم يُقيَّم بعد. */
public record RatingRow(Long studentId, String fullName, Integer commitment, Integer participation,
                        Integer homework, Integer behavior, String note) {}
