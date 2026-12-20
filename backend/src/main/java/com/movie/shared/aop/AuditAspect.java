package com.movie.shared.aop;

import com.movie.Security;
import com.movie.features.admin.service.AuditLogService;
import java.util.UUID;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class AuditAspect {
    private final AuditLogService audit;

    public AuditAspect(AuditLogService audit) { this.audit = audit; }

    @AfterReturning(pointcut = "@annotation(event)")
    public void record(JoinPoint method, Audited event) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Security.Principal actor)) return;
        var args = method.getArgs();
        Object id = event.idArgument() >= 0 && event.idArgument() < args.length ? args[event.idArgument()] : null;
        String entityId = id instanceof Long || id instanceof UUID ? id.toString() : null;
        try {
            audit.record(actor.userId(), event.action(), event.entityType(), entityId);
        } catch (RuntimeException error) {
            LoggerFactory.getLogger(AuditAspect.class).warn("Could not record audit event {} for {}",
                    event.action(), event.entityType());
        }
    }
}
