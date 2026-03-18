package com.codebuddy.demo.service;

import com.codebuddy.demo.dto.DashboardStatsResponse;
import com.codebuddy.demo.dto.OperationLogResponse;
import com.codebuddy.demo.dto.ReportQueryResponse;
import com.codebuddy.demo.model.OperationLog;
import com.codebuddy.demo.repository.OperationLogRepository;
import com.codebuddy.demo.repository.PermissionItemRepository;
import com.codebuddy.demo.repository.SystemSettingRepository;
import com.codebuddy.demo.repository.UserAccountRepository;
import com.codebuddy.demo.repository.UserGroupRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ReportService {

    private final OperationLogRepository operationLogRepository;
    private final UserAccountRepository userAccountRepository;
    private final UserGroupRepository userGroupRepository;
    private final PermissionItemRepository permissionItemRepository;
    private final SystemSettingRepository systemSettingRepository;

    public ReportService(OperationLogRepository operationLogRepository,
                         UserAccountRepository userAccountRepository,
                         UserGroupRepository userGroupRepository,
                         PermissionItemRepository permissionItemRepository,
                         SystemSettingRepository systemSettingRepository) {
        this.operationLogRepository = operationLogRepository;
        this.userAccountRepository = userAccountRepository;
        this.userGroupRepository = userGroupRepository;
        this.permissionItemRepository = permissionItemRepository;
        this.systemSettingRepository = systemSettingRepository;
    }

    @Transactional(readOnly = true)
    public ReportQueryResponse query(String module, String keyword, LocalDateTime startTime, LocalDateTime endTime) {
        Specification<OperationLog> specification = Specification.where(null);

        if (module != null && !module.isBlank()) {
            specification = specification.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("module"), module.trim()));
        }

        if (keyword != null && !keyword.isBlank()) {
            String pattern = "%" + keyword.trim() + "%";
            specification = specification.and((root, query, criteriaBuilder) -> criteriaBuilder.or(
                    criteriaBuilder.like(root.get("detail"), pattern),
                    criteriaBuilder.like(root.get("action"), pattern),
                    criteriaBuilder.like(root.get("operatorName"), pattern)
            ));
        }

        if (startTime != null) {
            specification = specification.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.greaterThanOrEqualTo(root.get("createdAt"), startTime));
        }

        if (endTime != null) {
            specification = specification.and((root, query, criteriaBuilder) ->
                    criteriaBuilder.lessThanOrEqualTo(root.get("createdAt"), endTime));
        }

        List<OperationLog> logs = operationLogRepository.findAll(specification, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        DashboardStatsResponse stats = new DashboardStatsResponse(
                userAccountRepository.count(),
                userGroupRepository.count(),
                permissionItemRepository.count(),
                systemSettingRepository.count(),
                operationLogRepository.count()
        );

        return new ReportQueryResponse(
                stats,
                logs.size(),
                logs.stream().map(this::toLogResponse).toList()
        );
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
