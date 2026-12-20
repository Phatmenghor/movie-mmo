package com.movie.features.auth.service;

import com.movie.Security;
import com.movie.features.auth.dto.UserDtos.*;
import com.movie.features.auth.dto.RoleDtos.*;
import com.movie.shared.dto.PaginationResponse;
import java.util.List;
import java.util.UUID;

public interface AdministrationService {
    PaginationResponse<UserResponse> searchUsers(UserFilterRequest filter);
    PaginationResponse<RoleResponse> searchRoles(RoleFilterRequest filter);
    UserResponse getUser(UUID id);
    UserResponse createUser(UserCreate body, Security.Principal actor);
    UserResponse updateUser(UUID id, UserUpdate body, Security.Principal actor);
    UserResponse deleteUser(UUID id, Security.Principal actor);
    PasswordResetResponse resetPassword(UUID id, Security.Principal actor);
    void revokeSessions(UUID id, Security.Principal actor);
    UserResponse profile(Security.Principal actor);
    UserResponse updateProfile(ProfileUpdate body, Security.Principal actor);
    void changePassword(PasswordChange body, Security.Principal actor);
    List<RoleResponse> roles();
    List<String> permissions();
    RoleResponse createRole(RoleRequest request, Security.Principal actor);
    RoleResponse updateRole(UUID id, RoleRequest request, Security.Principal actor);
    void deleteRole(UUID id, Security.Principal actor);
}
