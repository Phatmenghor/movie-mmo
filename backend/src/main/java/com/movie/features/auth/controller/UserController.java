package com.movie.features.auth.controller;

import com.movie.Security;
import com.movie.features.auth.dto.UserDtos.*;
import com.movie.features.auth.service.AdministrationService;
import com.movie.shared.aop.Audited;
import com.movie.shared.dto.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {
    private final AdministrationService service;

    public UserController(AdministrationService service) { this.service = service; }

    @GetMapping("/profile")
    public ApiResponse<UserResponse> profile(@AuthenticationPrincipal Security.Principal actor) {
        return ApiResponse.success("Profile retrieved successfully", service.profile(actor));
    }

    @PutMapping("/profile")
    @Audited(action = "UPDATE", entityType = "PROFILE")
    public ApiResponse<UserResponse> updateProfile(@Valid @RequestBody ProfileUpdate request, @AuthenticationPrincipal Security.Principal actor) {
        return ApiResponse.success("Profile updated successfully", service.updateProfile(request, actor));
    }

    @PostMapping("/change-password")
    @Audited(action = "CHANGE_PASSWORD", entityType = "USER")
    public ApiResponse<Void> changePassword(@Valid @RequestBody PasswordChange body, @AuthenticationPrincipal Security.Principal actor) {
        service.changePassword(body, actor);
        return ApiResponse.success("Password changed successfully");
    }
}
