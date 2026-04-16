package com.codebuddy.demo.controller;

import com.codebuddy.demo.dto.PermissionRequest;
import com.codebuddy.demo.dto.PermissionResponse;
import com.codebuddy.demo.model.UserAccount;
import com.codebuddy.demo.security.RequiredPermission;
import com.codebuddy.demo.service.PermissionManagementService;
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
@RequestMapping("/api/permissions")
@RequiredPermission("PERMISSION_MANAGE")
public class PermissionController {

    private final PermissionManagementService permissionManagementService;

    public PermissionController(PermissionManagementService permissionManagementService) {
        this.permissionManagementService = permissionManagementService;
    }

    @GetMapping
    public List<PermissionResponse> listPermissions() {
        return permissionManagementService.listPermissions();
    }

    @GetMapping("/{id}")
    public PermissionResponse getPermission(@PathVariable Long id) {
        return permissionManagementService.getPermission(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PermissionResponse createPermission(@Valid @RequestBody PermissionRequest request, HttpServletRequest servletRequest) {
        return permissionManagementService.createPermission(request, currentUsername(servletRequest));
    }

    @PutMapping("/{id}")
    public PermissionResponse updatePermission(@PathVariable Long id,
                                               @Valid @RequestBody PermissionRequest request,
                                               HttpServletRequest servletRequest) {
        return permissionManagementService.updatePermission(id, request, currentUsername(servletRequest));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePermission(@PathVariable Long id, HttpServletRequest servletRequest) {
        permissionManagementService.deletePermission(id, currentUsername(servletRequest));
    }

    private String currentUsername(HttpServletRequest request) {
        return ((UserAccount) request.getAttribute("currentUser")).getUsername();
    }
}
