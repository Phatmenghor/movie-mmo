package com.movie;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.movie.features.auth.repository.AccountRepository;
import com.movie.security.jwt.JWTGenerator;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
@EnableMethodSecurity
public class Security {
    public record Principal(long userId, UUID sessionId) implements java.security.Principal {
        @Override public String getName() { return Long.toString(userId); }
    }

    public static boolean validEmail(String value) {
        return value != null && value.length() <= 254 && value.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
    }

    public static boolean validPassword(String value) {
        return value != null && value.codePointCount(0, value.length()) >= 6
                && value.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    @Bean
    BCryptPasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(12); }

    @Bean
    ApplicationRunner seedAdmin(JdbcTemplate db, BCryptPasswordEncoder password,
                                @Value("${APP_ADMIN_EMAIL}") String email,
                                @Value("${APP_ADMIN_PASSWORD}") String initialPassword) {
        return args -> {
            if (!validPassword(initialPassword) || !validEmail(email)) {
                throw new IllegalArgumentException("Configure a valid admin email and a password of at least 6 characters and at most 72 UTF-8 bytes");
            }
            db.update("INSERT INTO users(email,password_hash,role) SELECT ?,?,'ADMIN' WHERE NOT EXISTS (SELECT 1 FROM users WHERE role='ADMIN' AND enabled AND NOT is_deleted) ON CONFLICT(email) WHERE NOT is_deleted DO NOTHING",
                    email.trim().toLowerCase(Locale.ROOT), password.encode(initialPassword));
        };
    }

    @Bean
    SecurityFilterChain chain(HttpSecurity http, JdbcTemplate db, JWTGenerator jwt, AccountRepository users,
                              ObjectMapper mapper) throws Exception {
        return http.csrf(csrf -> csrf.disable()) // Bearer API; cookie endpoints enforce same-origin requests and a custom header.
                .sessionManagement(config -> config.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(config -> config
                        .authenticationEntryPoint((req, res, ex) -> Errors.write(mapper, req, res, 401, "SESSION_EXPIRED"))
                        .accessDeniedHandler((req, res, ex) -> Errors.write(mapper, req, res, 403, "ACCESS_DENIED")))
                .authorizeHttpRequests(config -> config
                        .requestMatchers("/error", "/actuator/health", "/api/auth/login", "/api/v1/auth/**").permitAll()
                        .requestMatchers("/api/v1/users/**", "/api/admin/session", "/api/v1/admin/session").authenticated()
                        .requestMatchers("/api/admin/**", "/api/v1/admin/**").access((actor, context) -> {
                            String permission = permission(context.getRequest());
                            return new AuthorizationDecision(permission != null && actor.get().getAuthorities()
                                    .stream().anyMatch(authority -> permission.equals(authority.getAuthority())));
                        })
                        .requestMatchers("/api/**").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").hasRole("ADMIN")
                        .anyRequest().denyAll())
                .addFilterBefore(new OncePerRequestFilter() {
                    @Override
                    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
                            throws ServletException, IOException {
                        var authorization = req.getHeader("Authorization");
                        if (authorization != null && authorization.startsWith("Bearer ")) {
                            jwt.parseClaimsQuietly(authorization.substring(7)).ifPresent(claims -> {
                                if (!JWTGenerator.TYPE_ACCESS.equals(claims.get("type", String.class))) return;
                                try {
                                    var id = Long.parseLong(claims.get("userId", String.class));
                                    var session = UUID.fromString(claims.get("sid", String.class));
                                    var roles = db.queryForList("""
                                            SELECT u.role FROM auth_sessions s JOIN users u ON u.id=s.user_id
                                            WHERE s.id=? AND u.id=? AND u.enabled AND NOT u.is_deleted AND s.revoked_at IS NULL AND s.expires_at > now()
                                            """, String.class, session, id);
                                    if (roles.isEmpty()) return;
                                    var authorities = new ArrayList<SimpleGrantedAuthority>();
                                    authorities.add(new SimpleGrantedAuthority("ROLE_" + roles.getFirst()));
                                    users.permissions(roles.getFirst()).forEach(code -> authorities.add(new SimpleGrantedAuthority(code)));
                                    SecurityContextHolder.getContext().setAuthentication(
                                            new UsernamePasswordAuthenticationToken(new Principal(id, session), null, authorities));
                                } catch (IllegalArgumentException ignored) {
                                    SecurityContextHolder.clearContext();
                                }
                            });
                        }
                        chain.doFilter(req, res);
                    }
                }, UsernamePasswordAuthenticationFilter.class).build();
    }

    static String permission(HttpServletRequest request) {
        var path = request.getServletPath().replaceFirst("^/api(?:/v1)?/admin/", "");
        var parts = path.split("/");
        var method = request.getMethod();
        var action = switch (method) {
            case "GET", "HEAD" -> "VIEW";
            case "POST" -> "CREATE";
            case "PUT", "PATCH" -> "UPDATE";
            case "DELETE" -> "DELETE";
            default -> "";
        };
        return switch (parts[0]) {
            case "users" -> "USER_MANAGE";
            case "roles" -> "ROLE_MANAGE";
            case "permissions" -> "PERMISSION_MANAGE";
            case "audit-logs" -> "AUDIT_LOG_VIEW";
            case "settings" -> "SETTINGS_MANAGE";
            case "media" -> path.equals("media/upload-session") ? "MEDIA_CREATE" : "MEDIA_" + action;
            case "storage" -> "MEDIA_VIEW";
            case "ads" -> path.equals("ads/settings") ? "SETTINGS_MANAGE" : "ADVERTISEMENT_" + action;
            case "genres" -> "GENRE_" + action;
            case "providers" -> "VIDEO_PROVIDER_" + (method.equals("POST") ? "UPDATE" : action);
            case "sources" -> "VIDEO_SOURCE_CREATE";
            case "movies" -> parts.length > 2 && parts[2].equals("sources")
                    ? "VIDEO_SOURCE_" + (parts.length > 4 && parts[4].equals("verify") && method.equals("POST") ? "UPDATE" : action)
                    : "MOVIE_" + action;
            default -> null;
        };
    }
}
