package com.codebuddy.demo.dto;

public record BabyCareFeedingReferenceResponse(
        String label,
        String singleAmountRange,
        String dailyCountRange,
        String dailyTotalRange,
        String intervalHoursRange,
        int dailyTotalMinMl,
        int dailyTotalMaxMl
) {
}
