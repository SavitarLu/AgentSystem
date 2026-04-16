package com.codebuddy.demo.controller;

import com.codebuddy.demo.dto.UserGroupRequest;
import com.codebuddy.demo.dto.UserGroupResponse;
import com.codebuddy.demo.model.UserAccount;
import com.codebuddy.demo.security.RequiredPermission;
import com.codebuddy.demo.service.UserGroupManagementService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/groups")
@RequiredPermission("GROUP_MANAGE")
public class UserGroupController {

    private final UserGroupManagementService userGroupManagementService;

    public UserGroupController(UserGroupManagementService userGroupManagementService) {
        this.userGroupManagementService = userGroupManagementService;
    }

    @GetMapping
    public List<UserGroupResponse> listGroups() {
        return userGroupManagementService.listGroups();
    }

    @GetMapping("/{id}")
    public UserGroupResponse getGroup(@PathVariable Long id) {
        return userGroupManagementService.getGroup(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserGroupResponse createGroup(@Valid @RequestBody UserGroupRequest request, HttpServletRequest servletRequest) {
        return userGroupManagementService.createGroup(request, currentUsername(servletRequest));
    }

    @PutMapping("/{id}")
    public UserGroupResponse updateGroup(@PathVariable Long id,
                                         @Valid @RequestBody UserGroupRequest request,
                                         HttpServletRequest servletRequest) {
        return userGroupManagementService.updateGroup(id, request, currentUsername(servletRequest));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteGroup(@PathVariable Long id, HttpServletRequest servletRequest) {
        userGroupManagementService.deleteGroup(id, currentUsername(servletRequest));
    }

    private String currentUsername(HttpServletRequest request) {
        return ((UserAccount) request.getAttribute("currentUser")).getUsername();
    }
}
