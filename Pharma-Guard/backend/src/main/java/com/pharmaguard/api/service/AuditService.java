package com.pharmaguard.api.service;

import com.pharmaguard.api.domain.AuditLog;
import com.pharmaguard.api.dto.AuditDtos;
import com.pharmaguard.api.repo.AuditLogRepository;
import com.pharmaguard.api.security.AppUser;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    @Transactional(readOnly = true)
    public Page<AuditDtos.AuditView> search(String username, String action, Pageable pageable) {
        String userQuery = username == null || username.isBlank() ? null : username.trim();
        String actionQuery = action == null || action.isBlank() ? null : action.trim();
        return auditLogRepository.search(userQuery, actionQuery, pageable).map(log -> new AuditDtos.AuditView(
                log.getId(), log.getUsername(), log.getRole(), log.getAction(), log.getEntityType(),
                log.getEntityId(), log.getHttpMethod(), log.getPath(), log.getIpAddress(),
                log.getDetails(), log.getCreatedAt()
        ));
    }

    public void record(String action, String entityType, String entityId, String details) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = "system";
        String role = null;
        if (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {
            username = authentication.getName();
            if (authentication.getPrincipal() instanceof AppUser user) {
                role = user.getRole().name();
            }
        }
        persist(username, role, action, entityType, entityId, details);
    }

    public void recordAs(String username, String role, String action, String entityType,
                         String entityId, String details) {
        persist(username, role, action, entityType, entityId, details);
    }

    private void persist(String username, String role, String action, String entityType,
                         String entityId, String details) {
        try {
            AuditLog auditLog = new AuditLog();
            auditLog.setUsername(username);
            auditLog.setRole(role);
            auditLog.setAction(action);
            auditLog.setEntityType(entityType);
            auditLog.setEntityId(entityId);
            auditLog.setDetails(details);
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
                HttpServletRequest request = attributes.getRequest();
                auditLog.setHttpMethod(request.getMethod());
                String path = request.getRequestURI();
                auditLog.setPath(path.length() > 400 ? path.substring(0, 400) : path);
                String forwarded = request.getHeader("X-Forwarded-For");
                String ip = forwarded != null && !forwarded.isBlank()
                        ? forwarded.split(",")[0].trim()
                        : request.getRemoteAddr();
                auditLog.setIpAddress(ip);
            }
            auditLogRepository.save(auditLog);
        } catch (Exception ex) {
            log.error("Failed to persist audit log for action {} on {}", action, entityType, ex);
        }
    }
}
