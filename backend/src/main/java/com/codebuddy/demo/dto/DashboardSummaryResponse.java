package com.codebuddy.demo.dto;

import java.util.List;

public record DashboardSummaryResponse(
        DashboardStatsResponse stats,
        List<String> notices,
        List<OperationLogResponse> recentLogs
) {
}
