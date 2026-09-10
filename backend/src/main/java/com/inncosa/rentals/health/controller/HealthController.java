package com.inncosa.rentals.health.controller;

import com.inncosa.rentals.health.dto.ApiHealthResponse;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    private final Clock clock;
    private final String applicationName;
    private final String environment;

    public HealthController(
            Clock clock,
            @Value("${spring.application.name}") String applicationName,
            @Value("${app.environment:unknown}") String environment) {
        this.clock = clock;
        this.applicationName = applicationName;
        this.environment = environment;
    }

    @GetMapping
    public ApiHealthResponse getHealth() {
        return new ApiHealthResponse("UP", applicationName, environment, clock.instant());
    }
}
