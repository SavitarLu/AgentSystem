package com.codebuddy.demo.controller;

import com.codebuddy.demo.dto.UserCreateRequest;
import com.codebuddy.demo.dto.UserResponse;
import com.codebuddy.demo.dto.UserUpdateRequest;
import com.codebuddy.demo.model.UserAccount;
import com.codebuddy.demo.security.RequiredPermission;
import com.codebuddy.demo.service.UserManagementService;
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
@RequestMapping("/api/users")
@RequiredPermission("USER_MANAGE")
public class UserController {

    private final UserManagementService userManagementService;

    public UserController(UserManagementService userManagementService) {
        this.userManagementService = userManagementService;
    }

    @GetMapping
    public List<UserResponse> listUsers() {
        return userManagementService.listUsers();
    }

    @GetMapping("/{id}")
    public UserResponse getUser(@PathVariable Long id) {
        return userManagementService.getUser(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createUser(@Valid @RequestBody UserCreateRequest request, HttpServletRequest servletRequest) {
        return userManagementService.createUser(request, currentUsername(servletRequest));
    }

    @PutMapping("/{id}")
    public UserResponse updateUser(@PathVariable Long id,
                                   @Valid @RequestBody UserUpdateRequest request,
                                   HttpServletRequest servletRequest) {
        return userManagementService.updateUser(id, request, currentUsername(servletRequest));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@PathVariable Long id, HttpServletRequest servletRequest) {
        userManagementService.deleteUser(id, currentUsername(servletRequest));
    }

    private String currentUsername(HttpServletRequest request) {
        return ((UserAccount) request.getAttribute("currentUser")).getUsername();
    }
}
