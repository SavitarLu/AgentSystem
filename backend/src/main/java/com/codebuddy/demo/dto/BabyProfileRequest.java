package com.codebuddy.demo.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record BabyProfileRequest(
        @NotNull(message = "请选择宝宝出生日期")
        LocalDate birthDate
) {
}
