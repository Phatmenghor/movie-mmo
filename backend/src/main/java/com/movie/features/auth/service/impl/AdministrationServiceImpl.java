package com.movie.features.auth.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.movie.features.auth.dto.filter.RoleFilterRequest;
import com.movie.features.auth.dto.filter.UserFilterRequest;
import com.movie.features.auth.dto.request.PasswordChange;
import com.movie.features.auth.dto.request.ProfileUpdate;
import com.movie.features.auth.dto.request.RoleRequest;
import com.movie.features.auth.dto.request.UserCreate;
import com.movie.features.auth.dto.request.UserUpdate;
import com.movie.features.auth.dto.response.PasswordResetResponse;
import com.movie.features.auth.dto.response.RoleResponse;
import com.movie.features.auth.dto.response.UserResponse;
import com.movie.features.auth.mapper.RoleMapper;
import com.movie.features.auth.mapper.UserResponseAssembler;
import com.movie.features.auth.models.Role;
import com.movie.features.auth.repository.AccountRepository;
import com.movie.features.auth.repository.RoleRepository;
import com.movie.features.auth.repository.UserRepository;
import com.movie.features.auth.service.AdministrationService;
import com.movie.features.auth.service.AuthService;
import com.movie.features.auth.specification.RoleSpecification;
import com.movie.features.auth.specification.UserSpecification;
import com.movie.features.masterdata.service.MediaReferences;
import com.movie.security.Security;
import com.movie.shared.constant.StaffRoles;
import com.movie.shared.dto.PaginationResponse;
import com.movie.shared.mapper.PaginationMapper;
import com.movie.shared.pagination.PaginationUtils;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@org.springframework.stereotype.Service
@RequiredArgsConstructor
public class AdministrationServiceImpl implements AdministrationService {
    private final AccountRepository accounts;
    private final BCryptPasswordEncoder encoder;
    private final AuthService auth;
    private final UserResponseAssembler userMapper;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RoleMapper roleMapper;
    private final PaginationMapper pagination;
    private final ObjectMapper json;
    private final MediaReferences media;

    @Override
    public PaginationResponse<UserResponse> searchUsers(UserFilterRequest filter) {
        var sort =
                Map.of(
                        "displayName",
                        "displayName",
                        "email",
                        "email",
                        "role",
                        "role",
                        "roleName",
                        "role",
                        "status",
                        "enabled",
                        "createdAt",
                        "createdAt",
                        "updatedAt",
                        "updatedAt",
                        "lastLoginAt",
                        "lastLoginAt");
        var page =
                userRepository.findAll(
                        UserSpecification.filter(filter),
                        PaginationUtils.createPageable(
                                filter.getPageNo(),
                                filter.getPageSize(),
                                filter.getSortBy(),
                                filter.getSortDirection(),
                                sort,
                                "createdAt",
                                "id"));
        var ids =
                page.getContent().stream().map(com.movie.features.auth.models.User::getId).toList();
        var byId = new HashMap<UUID, Map<String, Object>>();
        accounts.byPublicIds(ids).forEach(row -> byId.put((UUID) row.get("public_id"), row));
        var content =
                ids.stream()
                        .map(byId::get)
                        .filter(java.util.Objects::nonNull)
                        .map(userMapper::toResponse)
                        .toList();
        return pagination.toPaginationResponse(page, content);
    }

    @Override
    public UserResponse getUser(UUID id) {
        return userMapper.toResponse(requireUser(resolveUser(id)));
    }

    @Transactional
    @Override
    public UserResponse createUser(UserCreate body, Security.Principal actor) {
        String email = body.getEmail();
        if (!Security.validEmail(email)) throw bad("Enter a valid email");
        checkPassword(body.getPassword());
        lockRoles();
        requireRole(body.getRole());
        long id =
                accounts.createAccount(
                        email.toLowerCase(Locale.ROOT),
                        body.getDisplayName(),
                        encoder.encode(body.getPassword()),
                        body.getRole(),
                        true,
                        readProfile(
                                        body.getDescription(),
                                        body.getPhoneNumber(),
                                        body.getBirthDate())
                                .toString(),
                        actor.getName());
        return userMapper.toResponse(requireUser(id));
    }

    @Transactional
    @Override
    public UserResponse updateUser(UUID publicId, UserUpdate body, Security.Principal actor) {
        long id = resolveUser(publicId);
        lockRoles();
        var user = requireLockedUser(id);
        var role = provided(body.getRole(), (String) user.get("role"));
        boolean enabled =
                body.getStatus() != null
                        ? active(body.getStatus())
                        : Boolean.TRUE.equals(user.get("enabled"));
        checkAdminStatus(actor, id, user, role, enabled);
        requireRole(role);
        var name = provided(body.getDisplayName(), (String) user.get("display_name"));
        if (name != null && name.isBlank()) throw bad("Name is required");
        accounts.updateAccount(
                id,
                name,
                role,
                enabled,
                readProfile(
                                body.getDescription(),
                                body.getPhoneNumber(),
                                body.getBirthDate())
                        .toString(),
                actor.getName());
        accountChanged(id, user, role, enabled);
        return userMapper.toResponse(requireUser(id));
    }

    @Transactional
    @Override
    public UserResponse deleteUser(UUID publicId, Security.Principal actor) {
        long id = resolveUser(publicId);
        lockRoles();
        var user = requireLockedUser(id);
        checkAdminStatus(actor, id, user, "", false);
        if (actor.getUserId() == id) throw bad("You cannot delete your own account");
        media.deleteReplaced(profileImages(user), Map.of(), "avatarUrl", "coverUrl");
        accounts.deleteAccount(id, actor.getName());
        auth.revokeOther(id, null);
        return userMapper.toResponse(user);
    }

    @Transactional
    @Override
    public PasswordResetResponse resetPassword(UUID publicId, Security.Principal actor) {
        long id = resolveUser(publicId);
        requireLockedUser(id);
        if (actor.getUserId() == id) throw bad("Use the profile page to change your own password");
        String temporary = auth.randomToken();
        accounts.changePassword(id, encoder.encode(temporary), actor.getName());
        auth.revokeOther(id, null);
        return new PasswordResetResponse(temporary);
    }

    @Transactional
    @Override
    public UserResponse revokeSessions(UUID publicId, Security.Principal actor) {
        long id = resolveUser(publicId);
        var user = requireLockedUser(id);
        auth.revokeOther(id, null);
        return userMapper.toResponse(user);
    }

    @Override
    public UserResponse profile(Security.Principal actor) {
        return userMapper.toResponse(requireUser(actor.getUserId()));
    }

    @Transactional
    @Override
    public UserResponse updateProfile(ProfileUpdate body, Security.Principal actor) {
        var account = requireLockedUser(actor.getUserId());
        String name = provided(body.getDisplayName(), (String) account.get("display_name"));
        if (name != null && name.isBlank()) throw bad("Name is required");
        var changes =
                readProfile(body.getDescription(), body.getPhoneNumber(), body.getBirthDate());
        updateProfileImages(body, account, changes);
        accounts.updateProfile(actor.getUserId(), name, changes.toString(), actor.getName());
        return profile(actor);
    }

    private void updateProfileImages(
            ProfileUpdate body, Map<String, Object> account, ObjectNode changes) {
        if (body.getAvatarUrl() == null && body.getCoverUrl() == null) return;
        boolean addingImage =
                (body.getAvatarUrl() != null && !body.getAvatarUrl().isBlank())
                        || (body.getCoverUrl() != null && !body.getCoverUrl().isBlank());
        if (addingImage && !StaffRoles.isStaff((String) account.get("role"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        if (body.getAvatarUrl() != null)
            changes.put("avatarUrl", media.asset(body.getAvatarUrl(), "general"));
        if (body.getCoverUrl() != null)
            changes.put("coverUrl", media.asset(body.getCoverUrl(), "general"));
        Map<String, Object> previous = profileImages(account);
        Map<String, Object> current = new HashMap<>(previous);
        for (String field : List.of("avatarUrl", "coverUrl")) {
            if (changes.has(field)) current.put(field, changes.path(field).asText(null));
        }
        media.deleteReplaced(previous, current, "avatarUrl", "coverUrl");
    }

    @Transactional
    @Override
    public UserResponse changePassword(PasswordChange body, Security.Principal actor) {
        var user = requireLockedUser(actor.getUserId());
        checkPassword(body.getNewPassword());
        if (!Security.validPassword(body.getCurrentPassword())
                || !encoder.matches(
                        body.getCurrentPassword(), (String) user.get("password_hash"))) {
            throw bad("Current password is incorrect");
        }
        if (body.getCurrentPassword().equals(body.getNewPassword()))
            throw bad("Choose a different password");
        accounts.changePassword(
                actor.getUserId(), encoder.encode(body.getNewPassword()), actor.getName());
        auth.revokeOther(actor.getUserId(), actor.getSessionId());
        return userMapper.toResponse(requireUser(actor.getUserId()));
    }

    @Override
    public List<RoleResponse> roles() {
        return roleRepository
                .findAll(
                        RoleSpecification.filter(new RoleFilterRequest()),
                        Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream()
                .map(this::roleResponse)
                .toList();
    }

    @Override
    public PaginationResponse<RoleResponse> searchRoles(RoleFilterRequest filter) {
        var sort =
                Map.of(
                        "name",
                        "name",
                        "code",
                        "code",
                        "createdAt",
                        "createdAt",
                        "updatedAt",
                        "updatedAt",
                        "userCount",
                        "userCount");
        var page =
                roleRepository.findAll(
                        RoleSpecification.filter(filter),
                        PaginationUtils.createPageable(
                                filter.getPageNo(),
                                filter.getPageSize(),
                                filter.getSortBy(),
                                filter.getSortDirection(),
                                sort,
                                "createdAt",
                                "id"));
        var content = page.getContent().stream().map(this::roleResponse).toList();
        return pagination.toPaginationResponse(page, content);
    }

    @Override
    public RoleResponse getRole(UUID id) {
        return roleResponse(requireRole(id));
    }

    private RoleResponse roleResponse(com.movie.features.auth.models.Role role) {
        return roleMapper.toResponse(role);
    }

    @Transactional
    @Override
    public RoleResponse createRole(RoleRequest request, Security.Principal actor) {
        if (request.getCode() == null || !request.getCode().matches("[A-Za-z][A-Za-z0-9_]{1,49}"))
            throw bad("Code: letters, digits, underscore (2-50)");
        String code = request.getCode().toUpperCase(Locale.ROOT);
        lockRoles();
        var role = roleMapper.toEntity(request, code, actor.getName());
        var saved = roleRepository.saveAndFlush(role);
        return roleResponse(saved);
    }

    @Transactional
    @Override
    public RoleResponse updateRole(UUID id, RoleRequest request, Security.Principal actor) {
        lockRoles();
        var role = requireRole(id);
        roleMapper.updateEntity(request, actor.getName(), role);
        roleRepository.flush();
        return roleResponse(role);
    }

    @Transactional
    @Override
    public RoleResponse deleteRole(UUID id, Security.Principal actor) {
        lockRoles();
        var role = requireRole(id);
        String code = role.getCode();
        if (StaffRoles.isStaff(code)) throw bad("Built-in roles cannot be deleted");
        if (accounts.countByRole(code) > 0) throw bad("This role still has assigned users");
        role.softDelete(actor.getName());
        role.setUpdatedBy(actor.getName());
        roleRepository.flush();
        return roleResponse(role);
    }

    private Role requireRole(UUID id) {
        return roleRepository
                .findByIdAndIsDeletedFalse(id)
                .orElseThrow(
                        () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Role not found"));
    }

    private void requireRole(String code) {
        if (code == null || !roleRepository.existsByCodeAndIsDeletedFalse(code))
            throw bad("Unknown role");
    }

    private Map<String, Object> requireLockedUser(long id) {
        accounts.lockAccount(id).orElseThrow(AdministrationServiceImpl::missingUser);
        return requireUser(id);
    }

    private Map<String, Object> requireUser(long id) {
        var user = accounts.get(id);
        if (user == null) throw missingUser();
        return user;
    }

    private void lockRoles() {
        roleRepository.lockAdminRole().orElseThrow();
        var actor =
                org.springframework.security.core.context.SecurityContextHolder.getContext()
                        .getAuthentication();
        if (actor != null && actor.getPrincipal() instanceof Security.Principal principal) {
            var user = accounts.get(principal.getUserId());
            if (user == null
                    || !Boolean.TRUE.equals(user.get("enabled"))
                    || !StaffRoles.ADMIN.equals(user.get("role"))) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
            }
        }
    }

    private void checkAdminStatus(
            Security.Principal actor,
            long id,
            Map<String, Object> current,
            String role,
            boolean enabled) {
        if (!StaffRoles.ADMIN.equals(current.get("role"))
                || (enabled && StaffRoles.ADMIN.equals(role))) return;
        if (actor.getUserId() == id) throw bad("Your account must remain an enabled administrator");
        if (Boolean.TRUE.equals(current.get("enabled")) && accounts.countActiveAdmins() <= 1) {
            throw bad("At least one administrator must remain active");
        }
    }

    private void accountChanged(
            long id, Map<String, Object> previous, String role, boolean enabled) {
        boolean roleChanged = !role.equals(previous.get("role"));
        boolean statusChanged = enabled != Boolean.TRUE.equals(previous.get("enabled"));
        if (roleChanged || statusChanged) auth.revokeOther(id, null);
    }

    private static boolean active(String status) {
        if ("ACTIVE".equals(status)) return true;
        if ("INACTIVE".equals(status)) return false;
        throw bad("Unknown account status");
    }

    private Map<String, Object> profileImages(Map<String, Object> account) {
        try {
            var profile = json.readTree(account.get("profile").toString());
            Map<String, Object> images = new HashMap<>();
            images.put("avatarUrl", profile.path("avatarUrl").asText(null));
            images.put("coverUrl", profile.path("coverUrl").asText(null));
            return images;
        } catch (java.io.IOException error) {
            throw new IllegalStateException("Cannot read profile", error);
        }
    }

    private ObjectNode readProfile(
            String description, String phoneNumber, java.time.LocalDate birthDate) {
        var profile = json.createObjectNode();
        put(profile, "description", description);
        var phone = provided(phoneNumber, "");
        if (!phone.isBlank() && !phone.matches("[+0-9 ()-]{5,30}"))
            throw bad("Enter a valid phone number");
        put(profile, "phoneNumber", phoneNumber);
        if (birthDate != null) put(profile, "birthDate", birthDate.toString());
        return profile;
    }

    private static void put(ObjectNode profile, String field, String value) {
        if (value != null) profile.put(field, value);
    }

    private static String provided(String value, String fallback) {
        return value == null ? fallback : value;
    }

    private static void checkPassword(String password) {
        if (!Security.validPassword(password))
            throw bad("Password must be at least 6 characters and at most 72 UTF-8 bytes");
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private long resolveUser(UUID id) {
        Long numeric = accounts.legacyId(id);
        if (numeric == null) throw missingUser();
        return numeric;
    }

    private static ResponseStatusException missingUser() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
    }
}
