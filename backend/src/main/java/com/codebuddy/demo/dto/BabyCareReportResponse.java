package com.codebuddy.demo.dto;

import java.util.List;

public record BabyCareReportResponse(
        BabyCareReportSummaryResponse summary,
        List<BabyCareDailyReportResponse> days,
        List<BabyCareRecordResponse> records
) {
}
