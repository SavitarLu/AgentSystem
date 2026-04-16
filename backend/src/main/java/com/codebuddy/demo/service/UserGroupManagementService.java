package com.codebuddy.demo.service;

import com.codebuddy.demo.dto.UserGroupRequest;
import com.codebuddy.demo.dto.UserGroupResponse;
import com.codebuddy.demo.exception.ConflictException;
import com.codebuddy.demo.exception.ResourceNotFoundException;
import com.codebuddy.demo.model.PermissionItem;
import com.codebuddy.demo.model.UserAccount;
import com.codebuddy.demo.model.UserGroup;
import com.codebuddy.demo.repository.PermissionItemRepository;
import com.codebuddy.demo.repository.UserAccountRepository;
import com.codebuddy.demo.repository.UserGroupRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class UserGroupManagementService {

    private final UserGroupRepository userGroupRepository;
    private final UserAccountRepository userAccountRepository;
    private final PermissionItemRepository permissionItemRepository;
    private final AuditLogService auditLogService;

    public UserGroupManagementService(UserGroupRepository userGroupRepository,
                                      UserAccountRepository userAccountRepository,
                                      PermissionItemRepository permissionItemRepository,
                                      AuditLogService auditLogService) {
        this.userGroupRepository = userGroupRepository;
        this.userAccountRepository = userAccountRepository;
        this.permissionItemRepository = permissionItemRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<UserGroupResponse> listGroups() {
        return userGroupRepository.findAllByOrderByIdAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserGroupResponse getGroup(Long id) {
        return toResponse(findGroup(id));
    }

    @Transactional
    public UserGroupResponse createGroup(UserGroupRequest request, String operator) {
        String code = request.code().trim();
        String name = request.name().trim();
        if (userGroupRepository.existsByCode(code)) {
            throw new ConflictException("用户组编码已存在");
        }
        if (userGroupRepository.existsByName(name)) {
            throw new ConflictException("用户组名称已存在");
        }

        UserGroup group = new UserGroup();
        applyRequest(group, request, code, name, null);
        UserGroup saved = userGroupRepository.save(group);
        auditLogService.record("用户组管理", "创建用户组", operator, "创建用户组 " + saved.getCode());
        return toResponse(saved);
    }

    @Transactional
    public UserGroupResponse updateGroup(Long id, UserGroupRequest request, String operator) {
        UserGroup group = findGroup(id);
        applyRequest(group, request, request.code().trim(), request.name().trim(), id);
        UserGroup saved = userGroupRepository.save(group);
        auditLogService.record("用户组管理", "更新用户组", operator, "更新用户组 " + saved.getCode());
        return toResponse(saved);
    }

    @Transactional
    public void deleteGroup(Long id, String operator) {
        UserGroup group = findGroup(id);
        userGroupRepository.delete(group);
        auditLogService.record("用户组管理", "删除用户组", operator, "删除用户组 " + group.getCode());
    }

    private void applyRequest(UserGroup group, UserGroupRequest request, String code, String name, Long id) {
        if (id != null && userGroupRepository.existsByCodeAndIdNot(code, id)) {
            throw new ConflictException("用户组编码已存在");
        }
        if (id != null && userGroupRepository.existsByNameAndIdNot(name, id)) {
            throw new ConflictException("用户组名称已存在");
        }

        group.setCode(code);
        group.setName(name);
        group.setDescription(request.description() == null ? "" : request.description().trim());
        group.setUsers(resolveUsers(request.userIds()));
        group.setPermissions(resolvePermissions(request.permissionIds()));
    }

    private Set<UserAccount> resolveUsers(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new LinkedHashSet<>();
        }

        Set<Long> normalizedIds = ids.stream()
                .filter(Objects::nonNull)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
        Map<Long, UserAccount> usersById = new LinkedHashMap<>();
        userAccountRepository.findAllById(normalizedIds)
                .forEach(user -> usersById.put(user.getId(), user));

        if (usersById.size() != normalizedIds.size()) {
            List<Long> missingIds = normalizedIds.stream()
                    .filter(id -> !usersById.containsKey(id))
                    .toList();
            throw new ResourceNotFoundException("以下用户不存在: " + joinIds(missingIds));
        }

        return new LinkedHashSet<>(usersById.values());
    }

    private Set<PermissionItem> resolvePermissions(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new LinkedHashSet<>();
        }

        Set<Long> normalizedIds = ids.stream()
                .filter(Objects::nonNull)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
        Map<Long, PermissionItem> permissionsById = new LinkedHashMap<>();
        permissionItemRepository.findAllById(normalizedIds)
                .forEach(permission -> permissionsById.put(permission.getId(), permission));

        if (permissionsById.size() != normalizedIds.size()) {
            List<Long> missingIds = normalizedIds.stream()
                    .filter(id -> !permissionsById.containsKey(id))
                    .toList();
            throw new ResourceNotFoundException("以下权限不存在: " + joinIds(missingIds));
        }

        return new LinkedHashSet<>(permissionsById.values());
    }

    private UserGroup findGroup(Long id) {
        return userGroupRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("用户组不存在"));
    }

    private UserGroupResponse toResponse(UserGroup group) {
        List<Long> userIds = group.getUsers().stream().map(UserAccount::getId).toList();
        List<String> usernames = group.getUsers().stream().map(UserAccount::getUsername).sorted().toList();
        List<Long> permissionIds = group.getPermissions().stream().map(PermissionItem::getId).toList();
        List<String> permissionCodes = group.getPermissions().stream().map(PermissionItem::getCode).sorted().toList();
        return new UserGroupResponse(
                group.getId(),
                group.getCode(),
                group.getName(),
                group.getDescription(),
                userIds,
                usernames,
                permissionIds,
                permissionCodes
        );
    }

    private String joinIds(List<Long> ids) {
        return ids.stream()
                .map(String::valueOf)
                .collect(java.util.stream.Collectors.joining(", "));
    }
}
