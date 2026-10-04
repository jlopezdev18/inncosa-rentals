package com.inncosa.rentals.payments.repository;

import com.inncosa.rentals.payments.domain.PaymentVoidAudit;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentVoidAuditRepository extends JpaRepository<PaymentVoidAudit, UUID> { }
