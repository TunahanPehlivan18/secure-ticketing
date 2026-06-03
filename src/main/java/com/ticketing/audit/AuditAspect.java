package com.ticketing.audit;

import com.ticketing.entity.AuditLog;
import com.ticketing.repository.AuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.annotation.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class AuditAspect {

    private final AuditLogRepository auditLogRepository;

    @AfterReturning(pointcut = "@annotation(auditable)", returning = "result")
    public void logSuccess(Auditable auditable, Object result) {
        saveLog(auditable.action(), auditable.resource());
    }

    private void saveLog(String action, String resource) {
        try {
            auditLogRepository.save(AuditLog.builder()
                    .actorId(extractActorId())
                    .action(action)
                    .resourceType(resource)
                    .ip(extractIp())
                    .userAgent(extractUserAgent())
                    .build());
        } catch (Exception e) {
            log.error("Failed to save audit log: action={} resource={} error={}", action, resource, e.getMessage(), e);
        }
    }

    private UUID extractActorId() {
        try {
            var auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.getPrincipal() instanceof String id) {
                return UUID.fromString(id);
            }
        } catch (Exception ignored) {}
        return null;
    }

    private String extractIp() {
        try {
            var attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                HttpServletRequest req = attrs.getRequest();
                String xff = req.getHeader("X-Forwarded-For");
                return xff != null ? xff.split(",")[0].trim() : req.getRemoteAddr();
            }
        } catch (Exception ignored) {}
        return "unknown";
    }

    private String extractUserAgent() {
        try {
            var attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) return attrs.getRequest().getHeader("User-Agent");
        } catch (Exception ignored) {}
        return null;
    }
}
