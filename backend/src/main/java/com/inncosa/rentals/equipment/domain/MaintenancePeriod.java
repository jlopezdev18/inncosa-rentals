package com.inncosa.rentals.equipment.domain;

import com.inncosa.rentals.availability.domain.DateInterval;
import com.inncosa.rentals.shared.error.ConflictException;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "maintenance_periods")
public class MaintenancePeriod {
    @Id private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipment_id", nullable = false)
    private Equipment equipment;
    @Column(name = "start_date", nullable = false) private LocalDate startDate;
    @Column(name = "end_date", nullable = false) private LocalDate endDate;
    @Column(nullable = false, length = 2000) private String reason;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "created_by", nullable = false, length = 120) private String createdBy;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;
    @Column(name = "updated_by", nullable = false, length = 120) private String updatedBy;
    @Column(name = "cancelled_at") private Instant cancelledAt;

    protected MaintenancePeriod() { }

    public static MaintenancePeriod create(Equipment equipment, LocalDate start, LocalDate end,
            String reason, Instant now, String user) {
        MaintenancePeriod period = new MaintenancePeriod();
        period.id = UUID.randomUUID();
        period.equipment = equipment;
        period.createdAt = now;
        period.createdBy = user;
        period.update(start, end, reason, now, user);
        return period;
    }

    public void requireCurrent() {
        if (cancelledAt != null) throw new ConflictException("El periodo de mantenimiento está cancelado");
    }

    public void update(LocalDate start, LocalDate end, String reason, Instant now, String user) {
        requireCurrent();
        new DateInterval(start, end);
        this.startDate = start;
        this.endDate = end;
        this.reason = reason;
        this.updatedAt = now;
        this.updatedBy = user;
    }

    public void cancel(Instant now, String user) {
        if (cancelledAt != null) return;
        cancelledAt = now;
        updatedAt = now;
        updatedBy = user;
    }

    public UUID getId() { return id; }
    public Equipment getEquipment() { return equipment; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public String getReason() { return reason; }
    public Instant getCreatedAt() { return createdAt; }
    public String getCreatedBy() { return createdBy; }
    public Instant getUpdatedAt() { return updatedAt; }
    public String getUpdatedBy() { return updatedBy; }
    public Instant getCancelledAt() { return cancelledAt; }
}
