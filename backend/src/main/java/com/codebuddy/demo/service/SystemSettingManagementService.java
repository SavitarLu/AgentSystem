package com.codebuddy.demo.service;

import com.codebuddy.demo.dto.SystemSettingResponse;
import com.codebuddy.demo.dto.SystemSettingUpdateRequest;
import com.codebuddy.demo.exception.ResourceNotFoundException;
import com.codebuddy.demo.model.SystemSetting;
import com.codebuddy.demo.repository.SystemSettingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SystemSettingManagementService {

    private final SystemSettingRepository systemSettingRepository;
    private final AuditLogService auditLogService;

    public SystemSettingManagementService(SystemSettingRepository systemSettingRepository, AuditLogService auditLogService) {
        this.systemSettingRepository = systemSettingRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<SystemSettingResponse> listSettings() {
        return systemSettingRepository.findAllByOrderByCategoryAscIdAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public SystemSettingResponse updateSetting(Long id, SystemSettingUpdateRequest request, String operator) {
        SystemSetting setting = systemSettingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("系统配置不存在"));
        setting.setValue(request.value().trim());
        SystemSetting saved = systemSettingRepository.save(setting);
        auditLogService.record("系统设置", "更新配置", operator, saved.getSettingKey() + " = " + saved.getValue());
        return toResponse(saved);
    }

    private SystemSettingResponse toResponse(SystemSetting setting) {
        return new SystemSettingResponse(
                setting.getId(),
                setting.getSettingKey(),
                setting.getName(),
                setting.getCategory(),
                setting.getValue()
        );
    }
}
