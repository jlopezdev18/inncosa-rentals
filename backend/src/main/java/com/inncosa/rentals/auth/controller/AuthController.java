package com.inncosa.rentals.auth.controller;

import com.inncosa.rentals.auth.dto.AuthDtos.ChangePasswordRequest;
import com.inncosa.rentals.auth.dto.AuthDtos.LoginRequest;
import com.inncosa.rentals.auth.dto.AuthDtos.MeResponse;
import com.inncosa.rentals.auth.dto.AuthDtos.PasswordResetConfirmRequest;
import com.inncosa.rentals.auth.dto.AuthDtos.PasswordResetRequest;
import com.inncosa.rentals.auth.security.CurrentUser;
import com.inncosa.rentals.auth.security.SessionCookies;
import com.inncosa.rentals.auth.service.AuthService;
import com.inncosa.rentals.auth.service.PasswordResetService;
import com.inncosa.rentals.auth.service.SessionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService auth;
    private final SessionService sessions;
    private final PasswordResetService passwordReset;
    private final SessionCookies cookies;

    public AuthController(AuthService auth, SessionService sessions, PasswordResetService passwordReset,
            SessionCookies cookies) {
        this.auth = auth;
        this.sessions = sessions;
        this.passwordReset = passwordReset;
        this.cookies = cookies;
    }

    @PostMapping("/login")
    public ResponseEntity<MeResponse> login(@Valid @RequestBody LoginRequest request) {
        SessionService.OpenedSession session = auth.login(request.phone(), request.password());
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookies.issue(session.token()))
                .body(MeResponse.of(session.user()));
    }

    /** Works without a valid session too, so a stale cookie can always be cleared. */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        String token = cookies.read(request);
        if (token != null) sessions.close(token);
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookies.clear()).build();
    }

    @GetMapping("/me")
    public MeResponse me() {
        return MeResponse.of(CurrentUser.require());
    }

    @PostMapping("/password")
    public MeResponse changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        return MeResponse.of(auth.changePassword(CurrentUser.require(), request.currentPassword(), request.newPassword()));
    }

    @PostMapping("/password-reset")
    public ResponseEntity<Void> requestPasswordReset(@Valid @RequestBody PasswordResetRequest request) {
        passwordReset.request(request.phone());
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/password-reset/confirm")
    public ResponseEntity<Void> confirmPasswordReset(@Valid @RequestBody PasswordResetConfirmRequest request) {
        passwordReset.confirm(request.token(), request.newPassword());
        return ResponseEntity.noContent().build();
    }
}
