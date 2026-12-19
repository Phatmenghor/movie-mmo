package com.movie.features.auth.service.impl;

import com.movie.Security;
import com.movie.features.admin.service.AuditLogService;
import com.movie.features.auth.repository.AccountRepository;
import com.movie.features.auth.mapper.UserMapper;
import com.movie.features.auth.mapper.RoleMapper;
import com.movie.features.auth.service.AdministrationService;
import com.movie.features.auth.service.AuthService;
import com.movie.features.auth.dto.UserDtos.*;
import com.movie.features.auth.dto.RoleDtos.*;
import com.movie.features.auth.repository.UserRepository;
import com.movie.features.auth.repository.RoleRepository;
import com.movie.features.auth.specification.UserSpecification;
import com.movie.features.auth.specification.RoleSpecification;
import com.movie.shared.mapper.PaginationMapper;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;


import com.fasterxml.jackson.databind.JsonNode;
import com.movie.features.media.service.MediaService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.movie.shared.dto.ApiResponse;
import com.movie.shared.dto.PaginationResponse;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@org.springframework.stereotype.Service
public class AdministrationServiceImpl implements AdministrationService {
    private static final Set<String> RESERVED = Set.of("USER_MANAGE", "ROLE_MANAGE", "PERMISSION_MANAGE");
    private static final Set<String> PROFILE_FIELDS = Set.of("description", "jobTitle", "location", "phoneNumber", "website", "birthDate");
    private final JdbcTemplate db;
    private final AccountRepository accounts;
    private final BCryptPasswordEncoder encoder;
    private final AuthService auth;
    private final AuditLogService audit;
    private final UserMapper userMapper;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RoleMapper roleMapper;
    private final PaginationMapper pagination;
    private final ObjectMapper json;
    private final MediaService media;

    public AdministrationServiceImpl(JdbcTemplate db, AccountRepository accounts, BCryptPasswordEncoder encoder, AuthService auth,
                   AuditLogService audit, ObjectMapper json, MediaService media, UserMapper userMapper,
                   UserRepository userRepository, RoleRepository roleRepository, RoleMapper roleMapper, PaginationMapper pagination) {
        this.db = db;
        this.accounts = accounts;
        this.encoder = encoder;
        this.auth = auth;
        this.audit = audit;
        this.json = json;
        this.media = media;
        this.userMapper = userMapper;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.roleMapper = roleMapper;
        this.pagination = pagination;
    }


    @Override
    public ApiResponse<PaginationResponse<Map<String, Object>>> searchUsers(UserFilterRequest filter) {
        var sort = Map.of("displayName", "displayName", "email", "email", "role", "role", "roleName", "role",
                "status", "enabled", "createdAt", "createdAt", "updatedAt", "updatedAt", "lastLoginAt", "lastLoginAt");
        var page = userRepository.findAll(UserSpecification.filter(filter), pageRequest(filter, sort, "createdAt"));
        var ids = page.getContent().stream().map(com.movie.features.auth.models.User::getId).toList();
        var byId = new HashMap<UUID, Map<String, Object>>();
        accounts.byPublicIds(ids).forEach(row -> byId.put((UUID) row.get("public_id"), row));
        var content = ids.stream().map(byId::get).filter(java.util.Objects::nonNull).map(userMapper::toResponse).toList();
        return ApiResponse.success("Users retrieved successfully", pagination.toPaginationResponse(page, content));
    }

    @Override
    public ApiResponse<Map<String, Object>> getUser(long id) {
        return ApiResponse.success("User retrieved successfully", userMapper.toResponse(requireUser(id)));
    }

    @Override
    public List<Map<String, Object>> legacyUsers() {
        return db.queryForList("SELECT id,email,role,enabled FROM users WHERE NOT is_deleted ORDER BY id");
    }

    @Transactional
    @Override
    public ApiResponse<Map<String, Object>> createUser(UserCreate body, Security.Principal actor) {
        long id = create(body.email(), body.displayName(), body.password(), body.role(), true, json.valueToTree(body), actor);
        return ApiResponse.success("User created successfully", userMapper.toResponse(requireUser(id)));
    }


    @Transactional
    @Override
    public Map<String, Object> legacyCreate(LegacyUser body, Security.Principal actor) {
        long id = create(body.email(), null, body.password(), body.role(), Boolean.TRUE.equals(body.enabled()), json.createObjectNode(), actor);
        return legacy(requireUser(id));
    }

    private long create(String email, String name, String password, String role, boolean enabled, JsonNode profile, Security.Principal actor) {
        if (!Security.validEmail(email)) throw bad("Enter a valid email");
        checkPassword(password);
        lockRoles();
        requireRole(role);
        long id = db.queryForObject("""
                INSERT INTO users(email,display_name,password_hash,role,enabled,profile,created_by,updated_by)
                VALUES (?,?,?,?,?,?::jsonb,?,?) RETURNING id
                """, Long.class, email.toLowerCase(Locale.ROOT), name, encoder.encode(password), role, enabled, profile(profile), actor.getName(), actor.getName());
        audit.record(actor.userId(), "CREATE", "USER", Long.toString(id));
        return id;
    }

    @Transactional
    @Override
    public ApiResponse<Map<String, Object>> updateUser(long id, JsonNode body, Security.Principal actor) {
        lockRoles();
        var user = requireLockedUser(id);
        var role = text(body, "role", 50, (String) user.get("role"));
        boolean enabled = body.hasNonNull("status") ? active(body.path("status").asText()) : Boolean.TRUE.equals(user.get("enabled"));
        checkAdminStatus(actor, id, user, role, enabled);
        requireRole(role);
        var name = text(body, "displayName", 120, (String) user.get("display_name"));
        if (name != null && name.isBlank()) throw bad("Name is required");
        db.update("UPDATE users SET display_name=?, role=?, enabled=?, profile=profile || ?::jsonb, updated_at=now(), updated_by=?, version=version+1 WHERE id=?",
                name, role, enabled, profile(body), actor.getName(), id);
        accountChanged(actor, id, user, role, enabled, false);
        return ApiResponse.success("User updated successfully", userMapper.toResponse(requireUser(id)));
    }

    @Transactional
    @Override
    public Map<String, Object> legacyUpdate(long id, LegacyUser body, Security.Principal actor) {
        if (body.enabled() == null || !Security.validEmail(body.email())) throw bad("Check email and status");
        lockRoles();
        var user = requireLockedUser(id);
        checkAdminStatus(actor, id, user, body.role(), body.enabled());
        requireRole(body.role());
        boolean passwordChanged = body.password() != null && !body.password().isBlank();
        if (passwordChanged) checkPassword(body.password());
        db.update("UPDATE users SET email=?, password_hash=coalesce(?,password_hash), role=?, enabled=?, updated_at=now(), updated_by=?, version=version+1 WHERE id=?",
                body.email().toLowerCase(Locale.ROOT), passwordChanged ? encoder.encode(body.password()) : null, body.role(), body.enabled(), actor.getName(), id);
        accountChanged(actor, id, user, body.role(), body.enabled(), passwordChanged);
        return legacy(requireUser(id));
    }

    @Transactional
    @Override
    public org.springframework.http.ResponseEntity<?> deleteUser(long id, Security.Principal actor, jakarta.servlet.http.HttpServletRequest request) {
        lockRoles();
        var user = requireLockedUser(id);
        checkAdminStatus(actor, id, user, "", false);
        if (actor.userId() == id) throw bad("You cannot delete your own account");
        db.update("UPDATE users SET enabled=false, is_deleted=true, deleted_at=now(), deleted_by=?, updated_by=?, updated_at=now(), version=version+1 WHERE id=?",
                actor.getName(), actor.getName(), id);
        auth.revokeOther(id, null);
        audit.record(actor.userId(), "DELETE", "USER", Long.toString(id));
        if (request.getServletPath().startsWith("/api/v1/")) return org.springframework.http.ResponseEntity.ok(ApiResponse.success("User deleted successfully", userMapper.toResponse(user)));
        return org.springframework.http.ResponseEntity.noContent().build();
    }

    @Transactional
    @Override
    public ApiResponse<Map<String, String>> resetPassword(long id, Security.Principal actor) {
        requireLockedUser(id);
        if (actor.userId() == id) throw bad("Use the profile page to change your own password");
        String temporary = auth.randomToken();
        db.update("UPDATE users SET password_hash=?, updated_at=now(), updated_by=?, version=version+1 WHERE id=?", encoder.encode(temporary), actor.getName(), id);
        auth.revokeOther(id, null);
        audit.record(actor.userId(), "PASSWORD_RESET", "USER", Long.toString(id));
        return ApiResponse.success("Password reset successfully", Map.of("defaultPassword", temporary));
    }

    @Transactional
    @Override
    public ApiResponse<Void> revokeSessions(long id, Security.Principal actor) {
        requireLockedUser(id);
        auth.revokeOther(id, null);
        audit.record(actor.userId(), "REVOKE_SESSIONS", "USER", Long.toString(id));
        return ApiResponse.success("Sessions revoked");
    }

    @Override
    public ApiResponse<Map<String, Object>> profile(Security.Principal actor) {
        return ApiResponse.success("Profile retrieved successfully", userMapper.toResponse(requireUser(actor.userId())));
    }

    @Transactional
    @Override
    public ApiResponse<Map<String, Object>> updateProfile(JsonNode body, Security.Principal actor) {
        var account = requireLockedUser(actor.userId());
        String name = text(body, "displayName", 120, (String) account.get("display_name"));
        if (name != null && name.isBlank()) throw bad("Name is required");
        var changes = readProfile(body);
        if (body.has("avatarUrl") || body.has("coverUrl")) {
            if (!accounts.permissions((String) account.get("role")).contains("MEDIA_CREATE")) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
            }
            media.lock();
            for (String field : List.of("avatarUrl", "coverUrl")) {
                if (body.has(field)) changes.put(field, media.asset(text(body, field, 150, ""), "general"));
            }
        }
        db.update("UPDATE users SET display_name=?, profile=profile || ?::jsonb, updated_at=now(), updated_by=?, version=version+1 WHERE id=?",
                name, changes.toString(), actor.getName(), actor.userId());
        audit.record(actor.userId(), "UPDATE", "PROFILE", actor.getName());
        return profile(actor);
    }

    @Transactional
    @Override
    public ApiResponse<Void> changePassword(PasswordChange body, Security.Principal actor) {
        var user = requireLockedUser(actor.userId());
        checkPassword(body.newPassword());
        if (!Security.validPassword(body.currentPassword()) || !encoder.matches(body.currentPassword(), (String) user.get("password_hash"))) {
            throw bad("Current password is incorrect");
        }
        if (body.currentPassword().equals(body.newPassword())) throw bad("Choose a different password");
        db.update("UPDATE users SET password_hash=?, updated_at=now(), updated_by=?, version=version+1 WHERE id=?", encoder.encode(body.newPassword()), actor.getName(), actor.userId());
        auth.revokeOther(actor.userId(), actor.sessionId());
        audit.record(actor.userId(), "CHANGE_PASSWORD", "USER", actor.getName());
        return ApiResponse.success("Password changed successfully");
    }

    @Override
    public ApiResponse<List<RoleResponse>> roles() {
        return ApiResponse.success("Roles retrieved successfully", roleRepository.findAll(RoleSpecification.filter(new RoleFilterRequest()), Sort.by("name")).stream().map(roleMapper::toResponse).toList());
    }

    @Override
    public ApiResponse<PaginationResponse<RoleResponse>> searchRoles(RoleFilterRequest filter) {
        var sort = Map.of("name", "name", "code", "code", "createdAt", "createdAt", "updatedAt", "updatedAt", "userCount", "userCount");
        var page = roleRepository.findAll(RoleSpecification.filter(filter), pageRequest(filter, sort, "createdAt"));
        var content = page.getContent().stream().map(roleMapper::toResponse).toList();
        return ApiResponse.success("Roles retrieved successfully", pagination.toPaginationResponse(page, content));
    }

    private PageRequest pageRequest(com.movie.shared.dto.BaseFilterRequest filter, Map<String, String> fields, String fallback) {
        String property = filter.getSortBy() == null ? fallback : fields.getOrDefault(filter.getSortBy(), fallback);
        var direction = "ASC".equalsIgnoreCase(filter.getSortDirection()) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return PageRequest.of(filter.getPageNo() == null ? 0 : filter.getPageNo() - 1,
                filter.getPageSize() == null ? 15 : filter.getPageSize(), Sort.by(direction, property, "id"));
    }

    @Override
    public ApiResponse<List<String>> permissions() {
        return ApiResponse.success("Permissions retrieved successfully", db.queryForList("SELECT code FROM permissions ORDER BY code", String.class));
    }

    @Transactional
    @Override
    public ApiResponse<RoleResponse> createRole(RoleRequest request, Security.Principal actor) {
        if (request.code() == null || !request.code().matches("[A-Za-z][A-Za-z0-9_]{1,49}")) throw bad("Code: letters, digits, underscore (2-50)");
        String code = request.code().toUpperCase(Locale.ROOT);
        lockRoles();
        UUID id = db.queryForObject("INSERT INTO roles(code,name,description,created_by,updated_by) VALUES (?,?,?,?,?) RETURNING id",
                UUID.class, code, request.name(), request.description(), actor.getName(), actor.getName());
        assignPermissions(code, request.permissions(), actor);
        audit.record(actor.userId(), "CREATE", "ROLE", code);
        return ApiResponse.success("Role created successfully", roleMapper.toResponse(roleRepository.findById(id).orElseThrow()));
    }

    @Transactional
    @Override
    public ApiResponse<RoleResponse> updateRole(UUID id, RoleRequest request, Security.Principal actor) {
        lockRoles();
        String code = roleCode(id);
        db.update("UPDATE roles SET name=?,description=?,updated_at=now(),updated_by=?,version=version+1 WHERE id=?", request.name(), request.description(), actor.getName(), id);
        assignPermissions(code, request.permissions(), actor);
        audit.record(actor.userId(), "UPDATE", "ROLE", code);
        return ApiResponse.success("Role updated successfully", roleMapper.toResponse(roleRepository.findById(id).orElseThrow()));
    }

    @Transactional
    @Override
    public ApiResponse<Void> deleteRole(UUID id, Security.Principal actor) {
        lockRoles();
        String code = roleCode(id);
        if (Set.of("ADMIN", "EDITOR").contains(code)) throw bad("Built-in roles cannot be deleted");
        if (db.queryForObject("SELECT count(*) FROM users WHERE role=? AND NOT is_deleted", Long.class, code) > 0) {
            throw bad("This role still has assigned users");
        }
        db.update("UPDATE roles SET is_deleted=true, deleted_at=now(), deleted_by=?, updated_by=?, updated_at=now(), version=version+1 WHERE id=?",
                actor.getName(), actor.getName(), id);
        audit.record(actor.userId(), "DELETE", "ROLE", code);
        return ApiResponse.success("Role deleted successfully");
    }

    private void assignPermissions(String code, Set<String> permissions, Security.Principal actor) {
        if (permissions == null) return;
        if (code.equals("ADMIN")) {
            if (!permissions.equals(Set.copyOf(accounts.permissions(code)))) throw bad("Administrator permissions cannot be changed");
            return;
        }
        if (permissions.stream().anyMatch(RESERVED::contains)) throw bad("Administrative permissions belong to the Administrator role");
        if (!db.queryForList("SELECT code FROM permissions", String.class).containsAll(permissions)) throw bad("Unknown permission");
        db.update("DELETE FROM role_permissions WHERE role_code=?", code);
        for (String permission : permissions) {
            db.update("INSERT INTO role_permissions(role_code,permission_code) VALUES (?,?)", code, permission);
        }
        audit.record(actor.userId(), "UPDATE", "PERMISSION", code);
    }

    private String roleCode(UUID id) {
        return db.queryForList("SELECT code FROM roles WHERE id=? AND NOT is_deleted", String.class, id).stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Role not found"));
    }

    private void requireRole(String code) {
        if (code == null || db.queryForList("SELECT code FROM roles WHERE code=? AND NOT is_deleted", String.class, code).isEmpty()) throw bad("Unknown role");
    }

    private Map<String, Object> requireLockedUser(long id) {
        if (db.queryForList("SELECT id FROM users WHERE id=? AND NOT is_deleted FOR UPDATE", Long.class, id).isEmpty()) throw missingUser();
        return requireUser(id);
    }

    private Map<String, Object> requireUser(long id) {
        var user = accounts.get(id);
        if (user == null) throw missingUser();
        return user;
    }

    private void lockRoles() {
        db.queryForObject("SELECT code FROM roles WHERE code='ADMIN' FOR UPDATE", String.class);
        var actor = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (actor != null && actor.getPrincipal() instanceof Security.Principal principal) {
            var user = accounts.get(principal.userId());
            if (user == null || !Boolean.TRUE.equals(user.get("enabled")) || !"ADMIN".equals(user.get("role"))) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
            }
        }
    }

    private void checkAdminStatus(Security.Principal actor, long id, Map<String, Object> current, String role, boolean enabled) {
        if (!"ADMIN".equals(current.get("role")) || (enabled && "ADMIN".equals(role))) return;
        if (actor.userId() == id) throw bad("Your account must remain an enabled administrator");
        if (Boolean.TRUE.equals(current.get("enabled")) &&
                db.queryForObject("SELECT count(*) FROM users WHERE role='ADMIN' AND enabled AND NOT is_deleted", Long.class) <= 1) {
            throw bad("At least one administrator must remain active");
        }
    }

    private void accountChanged(Security.Principal actor, long id, Map<String, Object> previous,
                                String role, boolean enabled, boolean passwordChanged) {
        boolean roleChanged = !role.equals(previous.get("role"));
        boolean statusChanged = enabled != Boolean.TRUE.equals(previous.get("enabled"));
        if (roleChanged || statusChanged || passwordChanged) auth.revokeOther(id, null);
        audit.record(actor.userId(), "UPDATE", "USER", Long.toString(id));
        if (roleChanged) audit.record(actor.userId(), "ROLE_ASSIGN", "USER", Long.toString(id));
        if (statusChanged) audit.record(actor.userId(), enabled ? "ENABLE" : "DISABLE", "USER", Long.toString(id));
        if (passwordChanged) audit.record(actor.userId(), "PASSWORD_RESET", "USER", Long.toString(id));
    }

    private static boolean active(String status) {
        if ("ACTIVE".equals(status)) return true;
        if ("INACTIVE".equals(status)) return false;
        throw bad("Unknown account status");
    }

    private static Map<String, Object> legacy(Map<String, Object> row) {
        return Map.of("id", row.get("id"), "email", row.get("email"), "role", row.get("role"), "enabled", row.get("enabled"));
    }

    private String profile(JsonNode body) { return readProfile(body).toString(); }

    private com.fasterxml.jackson.databind.node.ObjectNode readProfile(JsonNode body) {
        var profile = json.createObjectNode();
        for (String field : PROFILE_FIELDS) {
            int max = switch (field) { case "description" -> 500; case "website" -> 255; case "phoneNumber" -> 30; default -> 120; };
            if (!body.has(field)) continue;
            String value = text(body, field, max, "");
            if (field.equals("website") && !value.isBlank() && !value.matches("https?://\\S+")) throw bad("Website must start with http:// or https://");
            if (field.equals("phoneNumber") && !value.isBlank() && !value.matches("[+0-9 ()-]{5,30}")) throw bad("Enter a valid phone number");
            if (field.equals("birthDate") && !value.isBlank()) {
                try {
                    if (!LocalDate.parse(value).isBefore(LocalDate.now())) throw bad("Enter a birth date in the past");
                } catch (java.time.format.DateTimeParseException e) { throw bad("Enter a valid birth date"); }
            }
            profile.put(field, value);
        }
        return profile;
    }

    private static String text(JsonNode node, String field, int max, String fallback) {
        var value = node.get(field);
        if (value == null || value.isNull()) return fallback;
        if (!value.isTextual() || value.asText().length() > max) throw bad("Check the length and format of " + field);
        return value.asText().strip();
    }

    private static void checkPassword(String password) {
        if (!Security.validPassword(password)) throw bad("Password must be at least 6 characters and at most 72 UTF-8 bytes");
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    @Override
    public long resolveUser(UUID id) {
        Long numeric = accounts.legacyId(id);
        if (numeric == null) throw missingUser();
        return numeric;
    }

    private static ResponseStatusException missingUser() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
    }
}
