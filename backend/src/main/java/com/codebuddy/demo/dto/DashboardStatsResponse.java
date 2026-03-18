package com.codebuddy.demo.dto;

public record DashboardStatsResponse(
        long userCount,
        long groupCount,
        long permissionCount,
        long settingCount,
        long logCount
) {
}
