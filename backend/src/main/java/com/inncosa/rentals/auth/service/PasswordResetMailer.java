package com.inncosa.rentals.auth.service;

import com.inncosa.rentals.auth.config.AuthProperties;
import com.inncosa.rentals.users.domain.AppUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * Sends the reset link. Spring creates a JavaMailSender only when spring.mail.host is set
 * (for example smtp.gmail.com); without it the link is logged when app.auth.log-reset-links is true.
 */
@Component
public class PasswordResetMailer {
    private static final Logger log = LoggerFactory.getLogger(PasswordResetMailer.class);

    private final ObjectProvider<JavaMailSender> senders;
    private final AuthProperties properties;
    private final String mailUsername;

    public PasswordResetMailer(ObjectProvider<JavaMailSender> senders, AuthProperties properties,
            org.springframework.core.env.Environment environment) {
        this.senders = senders;
        this.properties = properties;
        this.mailUsername = environment.getProperty("spring.mail.username");
    }

    public void send(AppUser user, String link, long validMinutes) {
        JavaMailSender sender = senders.getIfAvailable();
        if (sender == null) {
            if (properties.logResetLinks()) {
                log.warn("Correo no configurado. Enlace para restablecer la contraseña de {}: {}", user.getName(), link);
            } else {
                log.error("No se envió el enlace para restablecer la contraseña: falta configurar spring.mail.host");
            }
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        String from = properties.mailFrom() != null && !properties.mailFrom().isBlank() ? properties.mailFrom() : mailUsername;
        if (from != null) message.setFrom(from);
        message.setTo(user.getEmail());
        message.setSubject("Inncosa Rentas: restablecer tu contraseña");
        message.setText("""
                Hola %s:

                Pediste restablecer tu contraseña de Inncosa Rentas. Abre este enlace para elegir una nueva:

                %s

                El enlace vence en %d minutos y solo se puede usar una vez.
                Si no fuiste tú, ignora este correo: tu contraseña no cambia.
                """.formatted(user.getName(), link, validMinutes));
        try {
            sender.send(message);
        } catch (MailException exception) {
            log.error("No se pudo enviar el correo para restablecer la contraseña", exception);
        }
    }
}
