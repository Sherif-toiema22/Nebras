package com.nebras.rating;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public final class RatingDtos {
    private RatingDtos() {}

    public record Entry(@NotNull Long studentId,
                        @NotNull @Min(1) @Max(5) Integer commitment,
                        @NotNull @Min(1) @Max(5) Integer participation,
                        @NotNull @Min(1) @Max(5) Integer homework,
                        @NotNull @Min(1) @Max(5) Integer behavior,
                        @Size(max = 300) String note) {}

    public record SaveRequest(@NotNull Long classroomId,
                              @NotNull @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])") String month,
                              @NotEmpty List<@Valid Entry> entries) {}

    public record SaveResult(int saved) {}

    /** تقييم شهر واحد كما يراه الطالب وولي أمره. */
    public record HistoryItem(LocalDate month, int commitment, int participation, int homework, int behavior,
                              double average, String note) {}
}
