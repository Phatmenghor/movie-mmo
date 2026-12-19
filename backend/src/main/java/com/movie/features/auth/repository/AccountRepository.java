package com.movie.features.auth.repository;


import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AccountRepository {
    public static final String SELECT = "SELECT u.*,r.name AS role_name FROM users u JOIN roles r ON r.code=u.role";
    private final JdbcTemplate db;

    public AccountRepository(JdbcTemplate db) {
        this.db = db;
    }

    public Map<String, Object> get(long id) {
        var rows = db.queryForList(SELECT + " WHERE u.id=? AND NOT u.is_deleted", id);
        return rows.isEmpty() ? null : rows.getFirst();
    }

    public List<String> permissions(String role) {
        return db.queryForList("SELECT permission_code FROM role_permissions WHERE role_code=? ORDER BY permission_code", String.class, role);
    }

    public Long legacyId(java.util.UUID id) {
        return db.queryForList("SELECT id FROM users WHERE public_id=? AND NOT is_deleted", Long.class, id)
                .stream().findFirst().orElse(null);
    }

    public List<Map<String, Object>> byPublicIds(List<java.util.UUID> ids) {
        if (ids.isEmpty()) return List.of();
        return new org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate(db).queryForList(
                SELECT + " WHERE u.public_id IN (:ids) AND NOT u.is_deleted", Map.of("ids", ids));
    }
}

