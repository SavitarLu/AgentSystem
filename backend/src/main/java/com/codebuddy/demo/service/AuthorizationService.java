package com.codebuddy.demo.service;

import com.codebuddy.demo.dto.UserProfileResponse;
import com.codebuddy.demo.exception.ForbiddenException;
import com.codebuddy.demo.model.PermissionItem;
import com.codebuddy.demo.model.UserAccount;
import com.codebuddy.demo.model.UserGroup;
import com.codebuddy.demo.repository.UserGroupRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuthorizationService {

    private final UserGroupRepository userGroupRepository;

    public AuthorizationService(UserGroupRepository userGroupRepository) {
        this.userGroupRepository = userGroupRepository;
    }

    @Transactional(readOnly = true)
    public UserProfileResponse buildUserProfile(UserAccount user) {
        List<UserGroup> groups = findGroups(user);
        List<String> groupCodes = groups.stream()
                .map(UserGroup::getCode)
                .sorted()
                .toList();
        List<String> permissionCodes = groups.stream()
                .flatMap(group -> group.getPermissions().stream())
                .map(PermissionItem::getCode)
                .distinct()
                .sorted()
                .toList();

        return new UserProfileResponse(
                user.getId(),
                user.getUsername(),
                user.getUsername(),
                groupCodes,
                permissionCodes
        );
    }

    @Transactional(readOnly = true)
    public void ensurePermission(UserAccount user, String permissionCode) {
        if (permissionCode == null || permissionCode.isBlank()) {
            return;
        }

        boolean granted = findGroups(user).stream()
                .flatMap(group -> group.getPermissions().stream())
                .map(PermissionItem::getCode)
                .anyMatch(permissionCode::equals);

        if (!granted) {
            throw new ForbiddenException("当前账号缺少权限: " + permissionCode);
        }
    }

    private List<UserGroup> findGroups(UserAccount user) {
        return userGroupRepository.findDistinctByUsers_IdOrderByIdAsc(user.getId());
    }
}
