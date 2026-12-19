package com.movie;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
class Security {
    private final SecretKey key;
    private final JdbcTemplate db;
    private final BCryptPasswordEncoder password = new BCryptPasswordEncoder(12);
    private final String origin;

    Security(JdbcTemplate db, @Value("${JWT_SECRET}") String secret,
             @Value("${PUBLIC_SITE_URL:http://localhost:3300}") String origin) {
        this.db = db;
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.origin = origin;
    }

    @Bean
    ApplicationRunner seedAdmin(@Value("${APP_ADMIN_EMAIL}") String email,
                                @Value("${APP_ADMIN_PASSWORD}") String initialPassword) {
        return args -> {
            if (!validPassword(initialPassword) || !validEmail(email)) {
                throw new IllegalArgumentException("Configure a valid admin email and a password of 12 to 72 bytes");
            }
            db.update("INSERT INTO users(email,password_hash,role) VALUES (?,?,'ADMIN') ON CONFLICT(email) DO NOTHING",
                    email.trim().toLowerCase(Locale.ROOT), password.encode(initialPassword));
        };
    }

    static boolean validEmail(String value) {
        return value != null && value.length() <= 254 && value.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
    }

    static boolean validPassword(String value) {
        return value != null && value.length() >= 12 && value.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    String hash(String value) {
        return password.encode(value);
    }

    Map<String, Object> login(String email, String value) {
        if (!validEmail(email) || !validPassword(value)) return null;
        var users = db.queryForList("SELECT * FROM users WHERE email=? AND enabled", email.toLowerCase(Locale.ROOT));
        if (users.isEmpty() || !password.matches(value, (String) users.getFirst().get("password_hash"))) return null;
        var user = users.getFirst();
        var token = Jwts.builder().issuer("movie-streaming").subject(user.get("id").toString())
                .issuedAt(new Date()).expiration(Date.from(Instant.now().plusSeconds(7200)))
                .signWith(key, Jwts.SIG.HS256).compact();
        return Map.of("token", token, "role", user.get("role"), "email", user.get("email"));
    }

    @Bean
    SecurityFilterChain chain(HttpSecurity http) throws Exception {
        var cors = new CorsConfiguration();
        cors.setAllowedOrigins(List.of(origin));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        cors.setAllowedMethods(List.of("GET", "HEAD", "POST", "PUT", "DELETE", "OPTIONS"));
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return http.cors(c -> c.configurationSource(source)).csrf(c -> c.disable())
                .sessionManagement(c -> c.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(c -> c.authenticationEntryPoint((req, res, ex) -> res.sendError(401)))
                .authorizeHttpRequests(c -> c.requestMatchers("/error", "/actuator/health", "/api/auth/login").permitAll()
                        .requestMatchers("/api/admin/users", "/api/admin/users/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/admin/providers", "/api/admin/providers/**").hasAnyRole("ADMIN", "EDITOR")
                        .requestMatchers("/api/admin/providers", "/api/admin/providers/**").hasRole("ADMIN")
                        .requestMatchers("/api/admin/**").hasAnyRole("ADMIN", "EDITOR")
                        .requestMatchers("/api/**").permitAll().anyRequest().denyAll())
                .addFilterBefore(new OncePerRequestFilter() {
                    @Override
                    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
                            throws ServletException, IOException {
                        var authorization = req.getHeader("Authorization");
                        if (authorization != null && authorization.startsWith("Bearer ")) {
                            try {
                                var id = Long.parseLong(Jwts.parser().verifyWith(key).requireIssuer("movie-streaming").build()
                                        .parseSignedClaims(authorization.substring(7)).getPayload().getSubject());
                                var users = db.queryForList("SELECT role FROM users WHERE id=? AND enabled", id);
                                if (!users.isEmpty()) {
                                    var roles = List.of(new SimpleGrantedAuthority("ROLE_" + users.getFirst().get("role")));
                                    SecurityContextHolder.getContext().setAuthentication(
                                            new UsernamePasswordAuthenticationToken(Long.toString(id), null, roles));
                                }
                            } catch (JwtException | IllegalArgumentException ignored) {
                                SecurityContextHolder.clearContext();
                            }
                        }
                        chain.doFilter(req, res);
                    }
                }, UsernamePasswordAuthenticationFilter.class).build();
    }
}
