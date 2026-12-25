package com.queuezero.backend.alert;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AlertRequest(@NotNull @Min(1) @Max(240) Integer maxMinutes) {
}
