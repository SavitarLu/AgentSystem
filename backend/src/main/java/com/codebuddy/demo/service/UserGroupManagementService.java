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

import java.util.LinkedHashSet;
import java.util.List;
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
        if (userGroupRepository.existsByCode(request.code())) {
            throw new ConflictException("用户组编码已存在");
        }

        UserGroup group = new UserGroup();
        applyRequest(group, request, null);
        UserGroup saved = userGroupRepository.save(group);
        auditLogService.record("用户组管理", "创建用户组", operator, "创建用户组 " + saved.getCode());
        return toResponse(saved);
    }

    @Transactional
    public UserGroupResponse updateGroup(Long id, UserGroupRequest request, String operator) {
        UserGroup group = findGroup(id);
        applyRequest(group, request, id);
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

    private void applyRequest(UserGroup group, UserGroupRequest request, Long id) {
        if (id != null && userGroupRepository.existsByCodeAndIdNot(request.code(), id)) {
            throw new ConflictException("用户组编码已存在");
        }
        if (id != null && userGroupRepository.existsByNameAndIdNot(request.name(), id)) {
            throw new ConflictException("用户组名称已存在");
        }

        group.setCode(request.code().trim());
        group.setName(request.name().trim());
        group.setDescription(request.description() == null ? "" : request.description().trim());
        group.setUsers(resolveUsers(request.userIds()));
        group.setPermissions(resolvePermissions(request.permissionIds()));
    }

    private Set<UserAccount> resolveUsers(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new LinkedHashSet<>();
        }
        return new LinkedHashSet<>(userAccountRepository.findAllById(ids));
    }

    private Set<PermissionItem> resolvePermissions(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new LinkedHashSet<>();
        }
        return new LinkedHashSet<>(permissionItemRepository.findAllById(ids));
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
}
