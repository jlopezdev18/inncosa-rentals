package com.inncosa.rentals.shared.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    private final boolean publicEquipmentApi;

    public SecurityConfig(@Value("${app.security.public-equipment-api:false}") boolean publicEquipmentApi) {
        this.publicEquipmentApi = publicEquipmentApi;
    }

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

                    if (publicEquipmentApi) {
                        authorize.requestMatchers("/api/v1/equipment/**").permitAll();
                    }

                    authorize.anyRequest().denyAll();
                });

        return http.build();
    }
}
