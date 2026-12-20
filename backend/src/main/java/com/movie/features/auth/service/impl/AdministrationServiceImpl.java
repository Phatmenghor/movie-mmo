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
import org.springframework.data.domain.Sort;


import com.movie.features.media.service.MediaService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.movie.shared.pagination.PaginationUtils;
import com.movie.shared.dto.PaginationResponse;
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
    public PaginationResponse<UserResponse> searchUsers(UserFilterRequest filter) {
        var sort = Map.of("displayName", "displayName", "email", "email", "role", "role", "roleName", "role",
                "status", "enabled", "createdAt", "createdAt", "updatedAt", "updatedAt", "lastLoginAt", "lastLoginAt");
        var page = userRepository.findAll(UserSpecification.filter(filter), PaginationUtils.createPageable(filter, sort, "createdAt", "id"));
        var ids = page.getContent().stream().map(com.movie.features.auth.models.User::getId).toList();
        var byId = new HashMap<UUID, Map<String, Object>>();
        accounts.byPublicIds(ids).forEach(row -> byId.put((UUID) row.get("public_id"), row));
        var content = ids.stream().map(byId::get).filter(java.util.Objects::nonNull).map(userMapper::toResponse).toList();
        return pagination.toPaginationResponse(page, content);
    }

    @Override
    public UserResponse getUser(UUID id) {
        return userMapper.toResponse(requireUser(resolveUser(id)));
    }


    @Transactional
    @Override
    public UserResponse createUser(UserCreate body, Security.Principal actor) {
        long id = create(body.email(), body.displayName(), body.password(), body.role(), true, body, actor);
        return userMapper.toResponse(requireUser(id));
    }



    private long create(String email, String name, String password, String role, boolean enabled, ProfileFields profile, Security.Principal actor) {
        if (!Security.validEmail(email)) throw bad("Enter a valid email");
        checkPassword(password);
        lockRoles();
        requireRole(role);
        long id = db.queryForObject("""
                INSERT INTO users(email,display_name,password_hash,role,enabled,profile,created_by,updated_by)
                VALUES (?,?,?,?,?,?::jsonb,?,?) RETURNING id
                """, Long.class, email.toLowerCase(Locale.ROOT), name, encoder.encode(password), role, enabled, profile(profile), actor.getName(), actor.getName());
        return id;
    }

    @Transactional
    @Override
    public UserResponse updateUser(UUID publicId, UserUpdate body, Security.Principal actor) {
        long id = resolveUser(publicId);
        lockRoles();
        var user = requireLockedUser(id);
        var role = provided(body.role(), (String) user.get("role"));
        boolean enabled = body.status() != null ? active(body.status()) : Boolean.TRUE.equals(user.get("enabled"));
        checkAdminStatus(actor, id, user, role, enabled);
        requireRole(role);
        var name = provided(body.displayName(), (String) user.get("display_name"));
        if (name != null && name.isBlank()) throw bad("Name is required");
        db.update("UPDATE users SET display_name=?, role=?, enabled=?, profile=profile || ?::jsonb, updated_at=now(), updated_by=?, version=version+1 WHERE id=?",
                name, role, enabled, profile(body), actor.getName(), id);
        accountChanged(actor, id, user, role, enabled);
        return userMapper.toResponse(requireUser(id));
    }


    @Transactional
    @Override
    public UserResponse deleteUser(UUID publicId, Security.Principal actor) {
        long id = resolveUser(publicId);
        lockRoles();
        var user = requireLockedUser(id);
        checkAdminStatus(actor, id, user, "", false);
        if (actor.userId() == id) throw bad("You cannot delete your own account");
        db.update("UPDATE users SET enabled=false, is_deleted=true, deleted_at=now(), deleted_by=?, updated_by=?, updated_at=now(), version=version+1 WHERE id=?",
                actor.getName(), actor.getName(), id);
        auth.revokeOther(id, null);
        return userMapper.toResponse(user);
    }

    @Transactional
    @Override
    public PasswordResetResponse resetPassword(UUID publicId, Security.Principal actor) {
        long id = resolveUser(publicId);
        requireLockedUser(id);
        if (actor.userId() == id) throw bad("Use the profile page to change your own password");
        String temporary = auth.randomToken();
        db.update("UPDATE users SET password_hash=?, updated_at=now(), updated_by=?, version=version+1 WHERE id=?", encoder.encode(temporary), actor.getName(), id);
        auth.revokeOther(id, null);
        return new PasswordResetResponse(temporary);
    }

    @Transactional
    @Override
    public void revokeSessions(UUID publicId, Security.Principal actor) {
        long id = resolveUser(publicId);
        requireLockedUser(id);
        auth.revokeOther(id, null);
    }

    @Override
    public UserResponse profile(Security.Principal actor) {
        return userMapper.toResponse(requireUser(actor.userId()));
    }

    @Transactional
    @Override
    public UserResponse updateProfile(ProfileUpdate body, Security.Principal actor) {
        var account = requireLockedUser(actor.userId());
        String name = provided(body.displayName(), (String) account.get("display_name"));
        if (name != null && name.isBlank()) throw bad("Name is required");
        var changes = readProfile(body);
        if (body.avatarUrl() != null || body.coverUrl() != null) {
            if (!accounts.permissions((String) account.get("role")).contains("MEDIA_CREATE")) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
            }
            media.lock();
            if (body.avatarUrl() != null) changes.put("avatarUrl", media.asset(body.avatarUrl(), "general"));
            if (body.coverUrl() != null) changes.put("coverUrl", media.asset(body.coverUrl(), "general"));
        }
        db.update("UPDATE users SET display_name=?, profile=profile || ?::jsonb, updated_at=now(), updated_by=?, version=version+1 WHERE id=?",
                name, changes.toString(), actor.getName(), actor.userId());
        return profile(actor);
    }

    @Transactional
    @Override
    public void changePassword(PasswordChange body, Security.Principal actor) {
        var user = requireLockedUser(actor.userId());
        checkPassword(body.newPassword());
        if (!Security.validPassword(body.currentPassword()) || !encoder.matches(body.currentPassword(), (String) user.get("password_hash"))) {
            throw bad("Current password is incorrect");
        }
        if (body.currentPassword().equals(body.newPassword())) throw bad("Choose a different password");
        db.update("UPDATE users SET password_hash=?, updated_at=now(), updated_by=?, version=version+1 WHERE id=?", encoder.encode(body.newPassword()), actor.getName(), actor.userId());
        auth.revokeOther(actor.userId(), actor.sessionId());
    }

    @Override
    public List<RoleResponse> roles() {
        return roleRepository.findAll(RoleSpecification.filter(new RoleFilterRequest()), Sort.by("name")).stream().map(roleMapper::toResponse).toList();
    }

    @Override
    public PaginationResponse<RoleResponse> searchRoles(RoleFilterRequest filter) {
        var sort = Map.of("name", "name", "code", "code", "createdAt", "createdAt", "updatedAt", "updatedAt", "userCount", "userCount");
        var page = roleRepository.findAll(RoleSpecification.filter(filter), PaginationUtils.createPageable(filter, sort, "createdAt", "id"));
        var content = page.getContent().stream().map(roleMapper::toResponse).toList();
        return pagination.toPaginationResponse(page, content);
    }

    @Override
    public List<String> permissions() {
        return db.queryForList("SELECT code FROM permissions ORDER BY code", String.class);
    }

    @Transactional
    @Override
    public RoleResponse createRole(RoleRequest request, Security.Principal actor) {
        if (request.code() == null || !request.code().matches("[A-Za-z][A-Za-z0-9_]{1,49}")) throw bad("Code: letters, digits, underscore (2-50)");
        String code = request.code().toUpperCase(Locale.ROOT);
        lockRoles();
        UUID id = db.queryForObject("INSERT INTO roles(code,name,description,created_by,updated_by) VALUES (?,?,?,?,?) RETURNING id",
                UUID.class, code, request.name(), request.description(), actor.getName(), actor.getName());
        assignPermissions(code, request.permissions(), actor);
        return roleMapper.toResponse(roleRepository.findById(id).orElseThrow());
    }

    @Transactional
    @Override
    public RoleResponse updateRole(UUID id, RoleRequest request, Security.Principal actor) {
        lockRoles();
        String code = roleCode(id);
        db.update("UPDATE roles SET name=?,description=?,updated_at=now(),updated_by=?,version=version+1 WHERE id=?", request.name(), request.description(), actor.getName(), id);
        assignPermissions(code, request.permissions(), actor);
        return roleMapper.toResponse(roleRepository.findById(id).orElseThrow());
    }

    @Transactional
    @Override
    public void deleteRole(UUID id, Security.Principal actor) {
        lockRoles();
        String code = roleCode(id);
        if (Set.of("ADMIN", "EDITOR").contains(code)) throw bad("Built-in roles cannot be deleted");
        if (db.queryForObject("SELECT count(*) FROM users WHERE role=? AND NOT is_deleted", Long.class, code) > 0) {
            throw bad("This role still has assigned users");
        }
        db.update("UPDATE roles SET is_deleted=true, deleted_at=now(), deleted_by=?, updated_by=?, updated_at=now(), version=version+1 WHERE id=?",
                actor.getName(), actor.getName(), id);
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
                                String role, boolean enabled) {
        boolean roleChanged = !role.equals(previous.get("role"));
        boolean statusChanged = enabled != Boolean.TRUE.equals(previous.get("enabled"));
        if (roleChanged || statusChanged) auth.revokeOther(id, null);
        if (roleChanged) audit.record(actor.userId(), "ROLE_ASSIGN", "USER", Long.toString(id));
        if (statusChanged) audit.record(actor.userId(), enabled ? "ENABLE" : "DISABLE", "USER", Long.toString(id));
    }

    private static boolean active(String status) {
        if ("ACTIVE".equals(status)) return true;
        if ("INACTIVE".equals(status)) return false;
        throw bad("Unknown account status");
    }


    private String profile(ProfileFields body) { return readProfile(body).toString(); }

    private com.fasterxml.jackson.databind.node.ObjectNode readProfile(ProfileFields body) {
        var profile = json.createObjectNode();
        put(profile, "description", body.description());
        put(profile, "jobTitle", body.jobTitle());
        put(profile, "location", body.location());
        var phone = provided(body.phoneNumber(), "");
        var website = provided(body.website(), "");
        if (!phone.isBlank() && !phone.matches("[+0-9 ()-]{5,30}")) throw bad("Enter a valid phone number");
        if (!website.isBlank() && !website.matches("https?://\\S+")) throw bad("Website must start with http:// or https://");
        put(profile, "phoneNumber", body.phoneNumber());
        put(profile, "website", body.website());
        if (body.birthDate() != null) put(profile, "birthDate", body.birthDate().toString());
        return profile;
    }

    private static void put(com.fasterxml.jackson.databind.node.ObjectNode profile, String field, String value) {
        if (value != null) profile.put(field, value.strip());
    }

    private static String provided(String value, String fallback) {
        return value == null ? fallback : value.strip();
    }

    private static void checkPassword(String password) {
        if (!Security.validPassword(password)) throw bad("Password must be at least 6 characters and at most 72 UTF-8 bytes");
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
