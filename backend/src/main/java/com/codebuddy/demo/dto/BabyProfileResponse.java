package com.codebuddy.demo.dto;

import java.time.LocalDate;

public record BabyProfileResponse(
        LocalDate birthDate
) {
}
