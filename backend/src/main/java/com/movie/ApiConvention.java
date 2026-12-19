package com.movie;

import com.movie.shared.dto.ApiResponse;
import com.movie.features.admin.service.AuditLogService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

@RestControllerAdvice
class ApiConvention implements ResponseBodyAdvice<Object> {
    @Override
    public boolean supports(MethodParameter type, Class<? extends HttpMessageConverter<?>> converter) {
        return type.getDeclaringClass() == com.movie.features.catalog.controller.CatalogController.class || type.getDeclaringClass() == com.movie.features.video.controller.VideoController.class
                || type.getDeclaringClass() == com.movie.features.catalog.controller.PublicCatalog.class
                || type.getDeclaringClass() == com.movie.features.media.controller.MediaController.class;
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter type, MediaType contentType,
                                  Class<? extends HttpMessageConverter<?>> converter, ServerHttpRequest request,
                                  ServerHttpResponse response) {
        if (body == null || body instanceof ApiResponse<?> || !request.getURI().getPath().startsWith("/api/v1/")) return body;
        return ApiResponse.success("Success", body);
    }
}

@Configuration
class CatalogAudit implements WebMvcConfigurer {
    private final AuditLogService audit;

    CatalogAudit(AuditLogService audit) { this.audit = audit; }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception error) {
                if (error != null || response.getStatus() < 200 || response.getStatus() >= 300) return;
                var authentication = SecurityContextHolder.getContext().getAuthentication();
                if (authentication == null || !(authentication.getPrincipal() instanceof Security.Principal actor)) return;
                String action = switch (request.getMethod()) {
                    case "POST" -> "CREATE";
                    case "PUT" -> "UPDATE";
                    case "DELETE" -> "DELETE";
                    default -> null;
                };
                if (action == null) return;
                String[] path = request.getServletPath().replaceFirst("^/api(?:/v1)?/admin/", "").split("/");
                String domain = switch (path[0]) {
                    case "movies" -> path.length > 2 && path[2].equals("sources") ? "VIDEO_SOURCE" : "MOVIE";
                    case "genres" -> "GENRE";
                    case "providers" -> "VIDEO_PROVIDER";
                    case "ads" -> path.length > 1 && path[1].equals("settings") ? "SETTINGS" : "ADVERTISEMENT";
                    default -> null;
                };
                if (domain == null) return;
                if (path[path.length - 1].equals("upload")) action = "UPLOAD";
                if (path.length > 2 && (path[path.length - 1].equals("test") || path[path.length - 1].equals("verify"))) action = "VERIFY";
                int idIndex = domain.equals("VIDEO_SOURCE") ? 3 : 1;
                String id = path.length > idIndex && path[idIndex].matches("[0-9]{1,19}") ? path[idIndex] : null;
                audit.record(actor.userId(), action, domain, id);
            }
        }).addPathPatterns("/api/admin/**", "/api/v1/admin/**");
    }
}
