package com.codebuddy.demo.service;

import com.codebuddy.demo.dto.UserCreateRequest;
import com.codebuddy.demo.dto.UserResponse;
import com.codebuddy.demo.dto.UserUpdateRequest;
import com.codebuddy.demo.exception.ConflictException;
import com.codebuddy.demo.exception.ResourceNotFoundException;
import com.codebuddy.demo.model.UserAccount;
import com.codebuddy.demo.model.UserGroup;
import com.codebuddy.demo.repository.UserAccountRepository;
import com.codebuddy.demo.repository.UserGroupRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class UserManagementService {

    private final UserAccountRepository userAccountRepository;
    private final UserGroupRepository userGroupRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    public UserManagementService(UserAccountRepository userAccountRepository,
                                 UserGroupRepository userGroupRepository,
                                 PasswordEncoder passwordEncoder,
                                 AuditLogService auditLogService) {
        this.userAccountRepository = userAccountRepository;
        this.userGroupRepository = userGroupRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listUsers() {
        return userAccountRepository.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(Long id) {
        return toResponse(findUser(id));
    }

    @Transactional
    public UserResponse createUser(UserCreateRequest request, String operator) {
        String username = request.username().trim();
        String wechatOpenId = normalizeWechatOpenId(request.wechatOpenId());
        if (userAccountRepository.existsByUsername(username)) {
            throw new ConflictException("用户名已存在");
        }
        if (StringUtils.hasText(wechatOpenId) && userAccountRepository.existsByWechatOpenId(wechatOpenId)) {
            throw new ConflictException("微信 OpenID 已绑定其他账号");
        }

        UserAccount user = new UserAccount();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password().trim()));
        user.setWechatOpenId(wechatOpenId);
        UserAccount saved = userAccountRepository.save(user);
        auditLogService.record("用户管理", "创建用户", operator, "创建用户 " + saved.getUsername());
        return toResponse(saved);
    }

    @Transactional
    public UserResponse updateUser(Long id, UserUpdateRequest request, String operator) {
        UserAccount user = findUser(id);
        String username = request.username().trim();
        String wechatOpenId = normalizeWechatOpenId(request.wechatOpenId());

        if (!user.getUsername().equals(username) && userAccountRepository.existsByUsername(username)) {
            throw new ConflictException("用户名已存在");
        }
        if (!java.util.Objects.equals(user.getWechatOpenId(), wechatOpenId)
                && StringUtils.hasText(wechatOpenId)
                && userAccountRepository.existsByWechatOpenId(wechatOpenId)) {
            throw new ConflictException("微信 OpenID 已绑定其他账号");
        }

        String previousUsername = user.getUsername();
        user.setUsername(username);
        user.setWechatOpenId(wechatOpenId);
        if (request.password() != null && !request.password().isBlank()) {
            user.setPassword(passwordEncoder.encode(request.password().trim()));
        }

        UserAccount saved = userAccountRepository.save(user);
        auditLogService.record("用户管理", "更新用户", operator, previousUsername + " -> " + saved.getUsername());
        return toResponse(saved);
    }

    @Transactional
    public void deleteUser(Long id, String operator) {
        UserAccount user = findUser(id);
        for (UserGroup group : userGroupRepository.findAll()) {
            if (group.getUsers().removeIf(item -> item.getId().equals(id))) {
                userGroupRepository.save(group);
            }
        }
        userAccountRepository.delete(user);
        auditLogService.record("用户管理", "删除用户", operator, "删除用户 " + user.getUsername());
    }

    private UserAccount findUser(Long id) {
        return userAccountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("用户不存在"));
    }

    private UserResponse toResponse(UserAccount user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getWechatOpenId());
    }

    private String normalizeWechatOpenId(String wechatOpenId) {
        if (!StringUtils.hasText(wechatOpenId)) {
            return null;
        }
        return wechatOpenId.trim();
    }
}
