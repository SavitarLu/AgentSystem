package com.codebuddy.demo.controller;

import com.codebuddy.demo.dto.SystemSettingResponse;
import com.codebuddy.demo.dto.SystemSettingUpdateRequest;
import com.codebuddy.demo.model.UserAccount;
import com.codebuddy.demo.security.RequiredPermission;
import com.codebuddy.demo.service.SystemSettingManagementService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/settings")
@RequiredPermission("SETTING_MANAGE")
public class SystemSettingController {

    private final SystemSettingManagementService systemSettingManagementService;

    public SystemSettingController(SystemSettingManagementService systemSettingManagementService) {
        this.systemSettingManagementService = systemSettingManagementService;
    }

    @GetMapping
    public List<SystemSettingResponse> listSettings() {
        return systemSettingManagementService.listSettings();
    }

    @PutMapping("/{id}")
    public SystemSettingResponse updateSetting(@PathVariable Long id,
                                               @Valid @RequestBody SystemSettingUpdateRequest request,
                                               HttpServletRequest servletRequest) {
        return systemSettingManagementService.updateSetting(id, request, currentUsername(servletRequest));
    }

    private String currentUsername(HttpServletRequest request) {
        return ((UserAccount) request.getAttribute("currentUser")).getUsername();
    }
}
