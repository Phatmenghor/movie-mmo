package com.movie.features.auth.controller;

import com.movie.features.auth.dto.request.PasswordChange;
import com.movie.features.auth.dto.request.ProfileUpdate;
import com.movie.features.auth.dto.response.UserResponse;
import com.movie.features.auth.service.AdministrationService;
import com.movie.shared.aop.Audited;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.security.Security;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {
    private final AdministrationService service;

    @GetMapping("/profile")
    public ApiResponse<UserResponse> profile(@AuthenticationPrincipal Security.Principal actor) {
        return ApiResponse.success("Profile retrieved successfully", service.profile(actor));
    }

    @PutMapping("/profile")
    @Audited(action = "UPDATE", entityType = "PROFILE")
    public ApiResponse<UserResponse> updateProfile(
            @Valid @RequestBody ProfileUpdate request,
            @AuthenticationPrincipal Security.Principal actor) {
        return ApiResponse.success(
                "Profile updated successfully", service.updateProfile(request, actor));
    }

    @PostMapping("/change-password")
    @Audited(action = "CHANGE_PASSWORD", entityType = "USER")
    public ApiResponse<UserResponse> changePassword(
            @Valid @RequestBody PasswordChange body,
            @AuthenticationPrincipal Security.Principal actor) {
        return ApiResponse.success(
                "Password changed successfully", service.changePassword(body, actor));
    }
}
