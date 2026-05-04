package com.codebuddy.demo.dto;

public record BabyCareReportSummaryResponse(
        long feedingCount,
        long stoolCount,
        int totalAmountMl,
        String lastFeedingAt,
        String lastStoolAt
) {
}
