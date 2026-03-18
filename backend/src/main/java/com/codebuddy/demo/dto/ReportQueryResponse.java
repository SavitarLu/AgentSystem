package com.codebuddy.demo.dto;

import java.util.List;

public record ReportQueryResponse(
        DashboardStatsResponse stats,
        long total,
        List<OperationLogResponse> logs
) {
}
