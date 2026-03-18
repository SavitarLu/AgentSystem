package com.codebuddy.demo.service;

import com.codebuddy.demo.dto.DashboardStatsResponse;
import com.codebuddy.demo.dto.DashboardSummaryResponse;
import com.codebuddy.demo.dto.OperationLogResponse;
import com.codebuddy.demo.model.OperationLog;
import com.codebuddy.demo.repository.OperationLogRepository;
import com.codebuddy.demo.repository.PermissionItemRepository;
import com.codebuddy.demo.repository.SystemSettingRepository;
import com.codebuddy.demo.repository.UserAccountRepository;
import com.codebuddy.demo.repository.UserGroupRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DashboardService {

    private final UserAccountRepository userAccountRepository;
    private final UserGroupRepository userGroupRepository;
    private final PermissionItemRepository permissionItemRepository;
    private final SystemSettingRepository systemSettingRepository;
    private final OperationLogRepository operationLogRepository;

    public DashboardService(UserAccountRepository userAccountRepository,
                            UserGroupRepository userGroupRepository,
                            PermissionItemRepository permissionItemRepository,
                            SystemSettingRepository systemSettingRepository,
                            OperationLogRepository operationLogRepository) {
        this.userAccountRepository = userAccountRepository;
        this.userGroupRepository = userGroupRepository;
        this.permissionItemRepository = permissionItemRepository;
        this.systemSettingRepository = systemSettingRepository;
        this.operationLogRepository = operationLogRepository;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getSummary() {
        DashboardStatsResponse stats = new DashboardStatsResponse(
                userAccountRepository.count(),
                userGroupRepository.count(),
                permissionItemRepository.count(),
                systemSettingRepository.count(),
                operationLogRepository.count()
        );

        List<String> notices = List.of(
                getSettingValue("welcome_notice", "欢迎使用智能执行系统，所有关键变更都会进入审计日志。"),
                getSettingValue("security_notice", "请定期轮换高权限账号密码，并为新增账号分配合理的用户组与权限。"),
                getSettingValue("report_notice", "报表查询支持按模块、时间范围和关键字过滤审计记录。")
        );

        List<OperationLogResponse> recentLogs = operationLogRepository.findTop8ByOrderByCreatedAtDescIdDesc().stream()
                .map(this::toLogResponse)
                .toList();

        return new DashboardSummaryResponse(stats, notices, recentLogs);
    }

    private String getSettingValue(String key, String fallback) {
        return systemSettingRepository.findBySettingKey(key)
                .map(setting -> setting.getValue())
                .orElse(fallback);
    }

    private OperationLogResponse toLogResponse(OperationLog log) {
        return new OperationLogResponse(
                log.getId(),
                log.getModule(),
                log.getAction(),
                log.getOperatorName(),
                log.getDetail(),
                log.getCreatedAt().toString()
        );
    }
}
