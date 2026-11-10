package com.inncosa.rentals.shared.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.security")
public record ApiAccessProperties(boolean publicEquipmentApi, boolean publicClientsApi,
        boolean publicRentalsApi, boolean publicAuditApi, boolean publicReportsApi,
        boolean publicCalendarApi, boolean publicPhotosApi) { }
