package com.pharmaguard.api.repo;

import com.pharmaguard.api.domain.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditLogRepository extends JpaRepository<AuditLog, java.util.UUID> {

    @Query("""
            select a from AuditLog a
            where (:username is null or lower(a.username) like lower(concat('%', :username, '%')))
              and (:action is null or a.action = :action)
            order by a.createdAt desc
            """)
    Page<AuditLog> search(@Param("username") String username, @Param("action") String action, Pageable pageable);
}
