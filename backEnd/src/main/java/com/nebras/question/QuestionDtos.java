package com.nebras.question;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public final class QuestionDtos {
    private QuestionDtos() {}

    public record OptionInput(@NotBlank @Size(max = 500) String text, boolean correct) {}

    /** إضافة سؤال اختيار من متعدد أو تعديله. الدرجة الافتراضية 1. */
    public record QuestionRequest(@NotBlank @Size(max = 2000) String body,
                                  @Size(max = 80) String unit,
                                  @Min(1) @Max(5) Integer difficulty,
                                  @Size(max = 60) String skill,
                                  @Size(max = 500) String explanation,
                                  @DecimalMin("0.25") @DecimalMax("20") BigDecimal score,
                                  @NotNull @Size(min = 2, max = 6) List<@Valid OptionInput> options) {}

    public record IdResponse(Long id) {}

    public record OptionView(Long id, String text, boolean correct) {}

    public record QuestionView(Long id, String body, String unit, Integer difficulty, String skill,
                               String explanation, BigDecimal score, boolean used, List<OptionView> options) {}
}
