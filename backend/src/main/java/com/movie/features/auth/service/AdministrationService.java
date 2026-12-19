package com.movie.features.auth.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.movie.Security;
import com.movie.features.auth.dto.UserDtos.*;
import com.movie.features.auth.dto.RoleDtos.*;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.dto.PaginationResponse;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface AdministrationService {
    ApiResponse<PaginationResponse<Map<String, Object>>> searchUsers(UserFilterRequest filter);
    ApiResponse<PaginationResponse<RoleResponse>> searchRoles(RoleFilterRequest filter);
    ApiResponse<Map<String, Object>> getUser(long id);
    List<Map<String, Object>> legacyUsers();
    ApiResponse<Map<String, Object>> createUser(UserCreate body, Security.Principal actor);
    Map<String, Object> legacyCreate(LegacyUser body, Security.Principal actor);
    ApiResponse<Map<String, Object>> updateUser(long id, JsonNode body, Security.Principal actor);
    Map<String, Object> legacyUpdate(long id, LegacyUser body, Security.Principal actor);
    org.springframework.http.ResponseEntity<?> deleteUser(long id, Security.Principal actor, jakarta.servlet.http.HttpServletRequest request);
    ApiResponse<Map<String, String>> resetPassword(long id, Security.Principal actor);
    ApiResponse<Void> revokeSessions(long id, Security.Principal actor);
    ApiResponse<Map<String, Object>> profile(Security.Principal actor);
    ApiResponse<Map<String, Object>> updateProfile(JsonNode body, Security.Principal actor);
    ApiResponse<Void> changePassword(PasswordChange body, Security.Principal actor);
    ApiResponse<List<RoleResponse>> roles();
    ApiResponse<List<String>> permissions();
    ApiResponse<RoleResponse> createRole(RoleRequest request, Security.Principal actor);
    ApiResponse<RoleResponse> updateRole(UUID id, RoleRequest request, Security.Principal actor);
    ApiResponse<Void> deleteRole(UUID id, Security.Principal actor);
    long resolveUser(UUID id);
}
