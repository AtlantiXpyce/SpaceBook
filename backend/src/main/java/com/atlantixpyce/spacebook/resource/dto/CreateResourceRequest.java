package com.atlantixpyce.spacebook.resource.dto;

import com.atlantixpyce.spacebook.resource.ResourceType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record CreateResourceRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull ResourceType type,
        @NotNull @Positive Integer capacity,
        @NotNull @PositiveOrZero @Digits(integer = 8, fraction = 2) BigDecimal hourlyRate) {}
