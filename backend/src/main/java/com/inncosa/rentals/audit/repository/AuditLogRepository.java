package com.inncosa.rentals.audit.repository;
import com.inncosa.rentals.audit.domain.AuditLog;
import java.util.UUID;
import org.springframework.data.jpa.repository.*;
public interface AuditLogRepository extends JpaRepository<AuditLog, UUID>, JpaSpecificationExecutor<AuditLog> { }
