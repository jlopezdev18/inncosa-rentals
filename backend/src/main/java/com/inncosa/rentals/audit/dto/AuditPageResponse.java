package com.inncosa.rentals.audit.dto;
import java.util.List;
public record AuditPageResponse(List<AuditLogResponse> records, long total, int page, int size) { }
