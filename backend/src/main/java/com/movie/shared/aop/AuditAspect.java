package com.movie.shared.aop;

import com.movie.features.admin.service.AuditLogService;
import com.movie.shared.security.Security;

import lombok.RequiredArgsConstructor;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Aspect
@Component
@RequiredArgsConstructor
public class AuditAspect {
    private final AuditLogService audit;

    @AfterReturning(pointcut = "@annotation(event)")
    public void record(JoinPoint method, Audited event) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        Long actor =
                authentication != null
                                && authentication.getPrincipal() instanceof Security.Principal user
                        ? user.getUserId()
                        : null;
        var args = method.getArgs();
        Object projectArg =
                event.projectArgument() >= 0 && event.projectArgument() < args.length
                        ? args[event.projectArgument()]
                        : null;
        String project =
                projectArg instanceof String value && value.matches("[a-z][a-z0-9-]{0,31}")
                        ? value
                        : null;
        if (actor == null && project == null) return;
        Object id =
                event.idArgument() >= 0 && event.idArgument() < args.length
                        ? args[event.idArgument()]
                        : null;
        String entityId = id instanceof Long || id instanceof UUID ? id.toString() : null;
        try {
            audit.record(
                    actor,
                    event.action(),
                    event.entityType(),
                    project == null
                            ? entityId
                            : (entityId == null ? project : project + "/" + entityId));
        } catch (RuntimeException error) {
            LoggerFactory.getLogger(AuditAspect.class)
                    .warn(
                            "Could not record audit event {} for {}",
                            event.action(),
                            event.entityType());
        }
    }
}
