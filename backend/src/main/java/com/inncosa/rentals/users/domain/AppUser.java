package com.inncosa.rentals.users.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "users")
public class AppUser {

    @Id
    private UUID id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 8, unique = true)
    private String phone;

    @Column(length = 254)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserRole role;

    /** Chosen by an admin; only kept for USER, the other roles get theirs from the role. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_permissions", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "permission", nullable = false, length = 40)
    private Set<Permission> permissions = new HashSet<>();

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "must_change_password", nullable = false)
    private boolean mustChangePassword;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Column(name = "password_changed_at", nullable = false)
    private Instant passwordChangedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "created_by", nullable = false, length = 120)
    private String createdBy;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "updated_by", nullable = false, length = 120)
    private String updatedBy;

    protected AppUser() {
    }

    /** New users always start with a temporary password they must replace on first login. */
    public static AppUser create(String name, String phone, String email, UserRole role,
            String temporaryPasswordHash, Instant now, String actor) {
        return create(name, phone, email, role, Set.of(), temporaryPasswordHash, now, actor);
    }

    public static AppUser create(String name, String phone, String email, UserRole role, Set<Permission> permissions,
            String temporaryPasswordHash, Instant now, String actor) {
        AppUser user = new AppUser();
        user.id = UUID.randomUUID();
        user.active = true;
        user.createdAt = now;
        user.createdBy = actor;
        user.updateDetails(name, phone, email, role, permissions, now, actor);
        user.assignTemporaryPassword(temporaryPasswordHash, now, actor);
        return user;
    }

    public void updateDetails(String name, String phone, String email, UserRole role, Set<Permission> permissions,
            Instant now, String actor) {
        this.name = name;
        this.phone = phone;
        this.email = email;
        this.role = role;
        this.permissions.clear();
        if (role == UserRole.USER) permissions.stream().filter(Permission::grantable).forEach(this.permissions::add);
        touch(now, actor);
    }

    public void assignTemporaryPassword(String hash, Instant now, String actor) {
        setPassword(hash, now, actor);
        this.mustChangePassword = true;
    }

    public void changePassword(String hash, Instant now) {
        setPassword(hash, now, name);
        this.mustChangePassword = false;
    }

    private void setPassword(String hash, Instant now, String actor) {
        this.passwordHash = hash;
        this.passwordChangedAt = now;
        this.failedLoginAttempts = 0;
        this.lockedUntil = null;
        touch(now, actor);
    }

    public void deactivate(Instant now, String actor) {
        this.active = false;
        touch(now, actor);
    }

    public void activate(Instant now, String actor) {
        this.active = true;
        this.failedLoginAttempts = 0;
        this.lockedUntil = null;
        touch(now, actor);
    }

    public boolean isLockedAt(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    /** Counts a wrong password and locks the account once the limit is reached. */
    public void recordFailedLogin(Instant now, int maxAttempts, Duration lockDuration) {
        if (lockedUntil != null && !lockedUntil.isAfter(now)) failedLoginAttempts = 0;
        failedLoginAttempts++;
        if (failedLoginAttempts >= maxAttempts) {
            lockedUntil = now.plus(lockDuration);
            failedLoginAttempts = 0;
        }
    }

    public void recordSuccessfulLogin(Instant now) {
        failedLoginAttempts = 0;
        lockedUntil = null;
        lastLoginAt = now;
    }

    private void touch(Instant now, String actor) {
        this.updatedAt = now;
        this.updatedBy = actor;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public UserRole getRole() { return role; }
    /** What the user may actually do: granted permissions for USER, everything the role allows otherwise. */
    public Set<Permission> getEffectivePermissions() { return role.effectivePermissions(permissions); }
    public String getPasswordHash() { return passwordHash; }
    public boolean isMustChangePassword() { return mustChangePassword; }
    public boolean isActive() { return active; }
    public Instant getLockedUntil() { return lockedUntil; }
    public Instant getLastLoginAt() { return lastLoginAt; }
    public Instant getCreatedAt() { return createdAt; }
}
