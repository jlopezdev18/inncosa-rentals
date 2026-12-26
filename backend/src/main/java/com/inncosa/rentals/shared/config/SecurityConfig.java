package com.inncosa.rentals.shared.config;

import com.inncosa.rentals.auth.security.JsonSecurityResponses;
import com.inncosa.rentals.auth.security.SessionAuthenticationFilter;
import com.inncosa.rentals.auth.security.SessionCookies;
import com.inncosa.rentals.auth.service.SessionService;
import com.inncosa.rentals.users.domain.Permission;
import java.time.Clock;
import java.util.Arrays;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;

/**
 * Every API call needs a login session (cookie set by /api/v1/auth/login), and each endpoint needs the
 * {@link Permission} it belongs to (granted as PERM_* authorities, see AuthenticatedUser). SUPERADMIN has
 * every permission; ADMIN all but voiding payments; a USER only those an admin chose. Users are managed
 * by SUPERADMIN and ADMIN. A user still on a temporary password only reaches the endpoints needed to
 * replace it.
 *
 * The app.security.public-*-api flags open an API without login. They exist for the integration tests
 * and must stay false outside them.
 */
@Configuration
@EnableConfigurationProperties(ApiAccessProperties.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class SecurityConfig {
    private static final String[] ALL_ROLES = { "SUPERADMIN", "ADMIN", "USER" };

    private final ApiAccessProperties access;

    public SecurityConfig(ApiAccessProperties access) { this.access = access; }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, SessionService sessions, SessionCookies cookies,
            Clock clock) throws Exception {
        http
                // The session cookie is SameSite=Lax and the API only accepts JSON, so other sites cannot
                // make the browser send an authenticated write. See SessionCookies.
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .addFilterBefore(new SessionAuthenticationFilter(sessions, cookies), AnonymousAuthenticationFilter.class)
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(JsonSecurityResponses.unauthorized(clock))
                        .accessDeniedHandler(JsonSecurityResponses.forbidden(clock)))
                .authorizeHttpRequests(authorize -> {
                    authorize.requestMatchers(
                            "/actuator/health/**",
                            "/api/v1/health",
                            "/v3/api-docs/**",
                            "/swagger-ui.html",
                            "/swagger-ui/**")
                            .permitAll();

                    authorize.requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/logout",
                            "/api/v1/auth/password-reset", "/api/v1/auth/password-reset/confirm").permitAll();
                    // Reachable with a temporary password, which grants no role yet.
                    authorize.requestMatchers("/api/v1/auth/me", "/api/v1/auth/password").authenticated();

                    // These come before the public flags so the flags never open them.
                    authorize.requestMatchers("/api/v1/users", "/api/v1/users/**").hasAnyRole("SUPERADMIN", "ADMIN");
                    authorize.requestMatchers(HttpMethod.POST, "/api/v1/rentals/*/payments/*/void")
                            .hasAuthority(Permission.PAYMENTS_VOID.authority());

                    // Photos are open to every signed-in role (the screens that show or upload them are gated by
                    // permission); nested routes must not inherit the broader inventory/rental test permissions.
                    var photos = authorize.requestMatchers("/api/v1/photos/**",
                            "/api/v1/equipment/*/photos", "/api/v1/equipment/*/photos/**",
                            "/api/v1/rentals/*/items/*/photos", "/api/v1/rentals/*/items/*/photos/**");
                    if (access.publicPhotosApi()) photos.permitAll();
                    else photos.hasAnyRole(ALL_ROLES);

                    // Push notifications: each user manages their own browsers; who is notified of what is
                    // decided when sending (PushNotifier).
                    authorize.requestMatchers("/api/v1/notifications/push/**").hasAnyRole(ALL_ROLES);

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
                        authorize.requestMatchers(HttpMethod.GET, "/api/v1/audit-logs").permitAll();
                    }
                    if (access.publicReportsApi()) {
                        authorize.requestMatchers(HttpMethod.GET, "/api/v1/reports/**").permitAll();
                    }
                    if (access.publicCalendarApi()) {
                        authorize.requestMatchers(HttpMethod.GET, "/api/v1/calendar").permitAll();
                    }

                    // Clients. Filling in a rental and the reports' client picker also read them.
                    authorize.requestMatchers(HttpMethod.GET, "/api/v1/clients", "/api/v1/clients/**")
                            .hasAnyAuthority(perms(Permission.CLIENTS_VIEW, Permission.CLIENTS_EDIT,
                                    Permission.RENTALS_CREATE, Permission.RENTALS_EDIT, Permission.REPORTS_VIEW));
                    authorize.requestMatchers(HttpMethod.POST, "/api/v1/clients").hasAuthority(perm(Permission.CLIENTS_CREATE));
                    authorize.requestMatchers(HttpMethod.PUT, "/api/v1/clients/*").hasAuthority(perm(Permission.CLIENTS_EDIT));

                    // Machines. Filling in a rental, the calendar filter and the reports also read them.
                    authorize.requestMatchers(HttpMethod.GET, "/api/v1/equipment", "/api/v1/equipment/**")
                            .hasAnyAuthority(perms(Permission.EQUIPMENT_VIEW, Permission.EQUIPMENT_EDIT,
                                    Permission.EQUIPMENT_STATUS, Permission.RENTALS_CREATE, Permission.RENTALS_EDIT,
                                    Permission.CALENDAR_VIEW, Permission.REPORTS_VIEW));
                    authorize.requestMatchers(HttpMethod.PATCH, "/api/v1/equipment/*/status")
                            .hasAuthority(perm(Permission.EQUIPMENT_STATUS));
                    authorize.requestMatchers("/api/v1/equipment/*/maintenance-periods", "/api/v1/equipment/*/maintenance-periods/**")
                            .hasAuthority(perm(Permission.EQUIPMENT_STATUS));
                    authorize.requestMatchers("/api/v1/equipment", "/api/v1/equipment/**")
                            .hasAuthority(perm(Permission.EQUIPMENT_EDIT));

                    // Rentals and payments.
                    authorize.requestMatchers(HttpMethod.GET, "/api/v1/rentals", "/api/v1/rentals/**")
                            .hasAnyAuthority(perms(Permission.RENTALS_VIEW, Permission.RENTALS_CREATE,
                                    Permission.RENTALS_EDIT, Permission.PAYMENTS_REGISTER));
                    authorize.requestMatchers(HttpMethod.POST, "/api/v1/rentals/*/payments")
                            .hasAuthority(perm(Permission.PAYMENTS_REGISTER));
                    authorize.requestMatchers(HttpMethod.POST, "/api/v1/rentals").hasAuthority(perm(Permission.RENTALS_CREATE));
                    authorize.requestMatchers(HttpMethod.POST, "/api/v1/rentals/availability", "/api/v1/rentals/*/confirm")
                            .hasAnyAuthority(perms(Permission.RENTALS_CREATE, Permission.RENTALS_EDIT));
                    authorize.requestMatchers(HttpMethod.POST, "/api/v1/rentals/*/cancel")
                            .hasAuthority(perm(Permission.RENTALS_CANCEL));
                    authorize.requestMatchers("/api/v1/rentals/**").hasAuthority(perm(Permission.RENTALS_EDIT));

                    authorize.requestMatchers(HttpMethod.GET, "/api/v1/calendar").hasAuthority(perm(Permission.CALENDAR_VIEW));
                    authorize.requestMatchers(HttpMethod.GET, "/api/v1/reports/**").hasAuthority(perm(Permission.REPORTS_VIEW));
                    authorize.requestMatchers(HttpMethod.GET, "/api/v1/audit-logs").hasAuthority(perm(Permission.AUDIT_VIEW));

                    // Anything not listed above is closed.
                    authorize.anyRequest().denyAll();
                });

        return http.build();
    }

    private static String perm(Permission permission) {
        return permission.authority();
    }

    private static String[] perms(Permission... permissions) {
        return Arrays.stream(permissions).map(Permission::authority).toArray(String[]::new);
    }
}
