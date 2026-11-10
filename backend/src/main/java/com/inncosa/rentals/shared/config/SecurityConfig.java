package com.inncosa.rentals.shared.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableConfigurationProperties(ApiAccessProperties.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class SecurityConfig {
    private final ApiAccessProperties access;

    public SecurityConfig(ApiAccessProperties access) { this.access = access; }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> {
                    authorize.requestMatchers(
                            "/actuator/health/**",
                            "/api/v1/health",
                            "/v3/api-docs/**",
                            "/swagger-ui.html",
                            "/swagger-ui/**")
                            .permitAll();

                    // Nested photo routes must not inherit the broader inventory/rental development permissions.
                    var photos = authorize.requestMatchers("/api/v1/photos/**",
                            "/api/v1/equipment/*/photos", "/api/v1/equipment/*/photos/**",
                            "/api/v1/rentals/*/items/*/photos", "/api/v1/rentals/*/items/*/photos/**");
                    if (access.publicPhotosApi()) photos.permitAll();
                    else photos.denyAll();

                    if (access.publicEquipmentApi()) {
                        authorize.requestMatchers("/api/v1/equipment/**").permitAll();
                    }

                    if (access.publicClientsApi()) {
                        authorize.requestMatchers("/api/v1/clients/**").permitAll();
                    }

                    if (access.publicRentalsApi()) {
                        authorize.requestMatchers("/api/v1/rentals/**").permitAll();
                    }

                    if (access.publicAuditApi()) {
                        authorize.requestMatchers(org.springframework.http.HttpMethod.GET, "/api/v1/audit-logs").permitAll();
                    }
                    if (access.publicReportsApi()) {
                        authorize.requestMatchers(org.springframework.http.HttpMethod.GET, "/api/v1/reports/**").permitAll();
                    }
                    if (access.publicCalendarApi()) {
                        authorize.requestMatchers(org.springframework.http.HttpMethod.GET, "/api/v1/calendar").permitAll();
                    }
                    authorize.anyRequest().denyAll();
                });

        return http.build();
    }
}
