package com.movie.features.auth.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.movie.Security;
import com.movie.features.auth.dto.UserDtos.*;
import com.movie.features.auth.dto.RoleDtos.*;
import com.movie.features.auth.service.AdministrationService;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.dto.PaginationResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
public class UserController {
    private final AdministrationService service;

    public UserController(AdministrationService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/users/profile")
    public ApiResponse<Map<String, Object>> profile(@AuthenticationPrincipal Security.Principal actor) {
        return service.profile(actor);
    }

    @PutMapping("/api/v1/users/profile")
    public ApiResponse<Map<String, Object>> updateProfile(@RequestBody JsonNode body, @AuthenticationPrincipal Security.Principal actor) {
        return service.updateProfile(body, actor);
    }

    @PostMapping("/api/v1/users/change-password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody PasswordChange body, @AuthenticationPrincipal Security.Principal actor) {
        return service.changePassword(body, actor);
    }
}
