package com.inncosa.rentals.auth.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param sessionDuration how long a login lasts before asking for the password again
 * @param cookieSecure    send the session cookie only over HTTPS; false only for local HTTP
 * @param publicUrl       frontend address used to build the password reset link
 * @param mailFrom        sender of password reset emails; defaults to spring.mail.username
 * @param logResetLinks   write reset links to the log when no mail server is configured (local only)
 * @param bootstrapAdmin  first admin, created only while the users table is empty
 */
@ConfigurationProperties("app.auth")
public record AuthProperties(
        @DefaultValue("30d") Duration sessionDuration,
        @DefaultValue("true") boolean cookieSecure,
        @DefaultValue("http://localhost:3000") String publicUrl,
        String mailFrom,
        @DefaultValue("false") boolean logResetLinks,
        @DefaultValue BootstrapAdmin bootstrapAdmin) {

    public record BootstrapAdmin(String name, String phone, String email, String password) {
        public boolean configured() {
            return phone != null && !phone.isBlank() && password != null && !password.isBlank();
        }
    }
}
