package com.codebuddy.demo.service;

import com.codebuddy.demo.dto.PermissionRequest;
import com.codebuddy.demo.dto.PermissionResponse;
import com.codebuddy.demo.exception.ConflictException;
import com.codebuddy.demo.exception.ResourceNotFoundException;
import com.codebuddy.demo.model.PermissionItem;
import com.codebuddy.demo.model.UserGroup;
import com.codebuddy.demo.repository.PermissionItemRepository;
import com.codebuddy.demo.repository.UserGroupRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PermissionManagementService {

    private final PermissionItemRepository permissionItemRepository;
    private final UserGroupRepository userGroupRepository;
    private final AuditLogService auditLogService;

    public PermissionManagementService(PermissionItemRepository permissionItemRepository,
                                       UserGroupRepository userGroupRepository,
                                       AuditLogService auditLogService) {
        this.permissionItemRepository = permissionItemRepository;
        this.userGroupRepository = userGroupRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<PermissionResponse> listPermissions() {
        return permissionItemRepository.findAllByOrderByModuleAscNameAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PermissionResponse getPermission(Long id) {
        return toResponse(findPermission(id));
    }

    @Transactional
    public PermissionResponse createPermission(PermissionRequest request, String operator) {
        String code = request.code().trim();
        if (permissionItemRepository.existsByCode(code)) {
            throw new ConflictException("权限编码已存在");
        }

        PermissionItem item = new PermissionItem();
        item.setCode(code);
        item.setName(request.name().trim());
        item.setModule(request.module().trim());
        item.setDescription(normalize(request.description()));
        PermissionItem saved = permissionItemRepository.save(item);
        auditLogService.record("权限管理", "创建权限", operator, "创建权限 " + saved.getCode());
        return toResponse(saved);
    }

    @Transactional
    public PermissionResponse updatePermission(Long id, PermissionRequest request, String operator) {
        PermissionItem item = findPermission(id);
        String code = request.code().trim();
        if (permissionItemRepository.existsByCodeAndIdNot(code, id)) {
            throw new ConflictException("权限编码已存在");
        }

        String previousCode = item.getCode();
        item.setCode(code);
        item.setName(request.name().trim());
        item.setModule(request.module().trim());
        item.setDescription(normalize(request.description()));
        PermissionItem saved = permissionItemRepository.save(item);
        auditLogService.record("权限管理", "更新权限", operator, previousCode + " -> " + saved.getCode());
        return toResponse(saved);
    }

    @Transactional
    public void deletePermission(Long id, String operator) {
        PermissionItem item = findPermission(id);
        for (UserGroup group : userGroupRepository.findAll()) {
            if (group.getPermissions().removeIf(permission -> permission.getId().equals(id))) {
                userGroupRepository.save(group);
            }
        }
        permissionItemRepository.delete(item);
        auditLogService.record("权限管理", "删除权限", operator, "删除权限 " + item.getCode());
    }

    private PermissionItem findPermission(Long id) {
        return permissionItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("权限不存在"));
    }

    private PermissionResponse toResponse(PermissionItem item) {
        return new PermissionResponse(item.getId(), item.getCode(), item.getName(), item.getModule(), item.getDescription());
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }
}
