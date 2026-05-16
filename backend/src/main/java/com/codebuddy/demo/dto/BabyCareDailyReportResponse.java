package com.codebuddy.demo.dto;

public record BabyCareDailyReportResponse(
        String date,
        Integer ageInDays,
        String ageLabel,
        long feedingCount,
        long stoolCount,
        int totalAmountMl,
        BabyCareFeedingReferenceResponse feedingReference,
        String dailyTotalStatus,
        String dailyTotalStatusName,
        Integer dailyTotalDiffMl,
        String firstRecordAt,
        String lastRecordAt
) {
}
