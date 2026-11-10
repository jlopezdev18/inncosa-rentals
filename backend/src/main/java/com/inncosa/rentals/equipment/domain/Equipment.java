package com.inncosa.rentals.equipment.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "equipment")
public class Equipment {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, columnDefinition = "text")
    private String description;

    @Column(length = 120)
    private String brand;

    @Column(length = 120)
    private String model;

    @Column(name = "year")
    private Integer year;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EquipmentStatus status;

    @Column(name = "main_photo_key", length = 500)
    private String mainPhotoKey;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "created_by", nullable = false, length = 120)
    private String createdBy;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "updated_by", nullable = false, length = 120)
    private String updatedBy;

    protected Equipment() {
    }

    private Equipment(
            UUID id,
            String code,
            String name,
            String description,
            String brand,
            String model,
            Integer year,
            String mainPhotoKey,
            Instant createdAt,
            String createdBy) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.description = description;
        this.brand = brand;
        this.model = model;
        this.year = year;
        this.status = EquipmentStatus.AVAILABLE;
        this.mainPhotoKey = mainPhotoKey;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
        this.updatedAt = createdAt;
        this.updatedBy = createdBy;
    }

    public static Equipment create(
            String code,
            String name,
            String description,
            String brand,
            String model,
            Integer year,
            String mainPhotoKey,
            Instant createdAt,
            String createdBy) {
        return new Equipment(
                UUID.randomUUID(),
                code,
                name,
                description,
                brand,
                model,
                year,
                mainPhotoKey,
                createdAt,
                createdBy);
    }

    public void updateDetails(
            String name,
            String description,
            String brand,
            String model,
            Integer year,
            String mainPhotoKey,
            Instant updatedAt,
            String updatedBy) {
        this.name = name;
        this.description = description;
        this.brand = brand;
        this.model = model;
        this.year = year;
        this.mainPhotoKey = mainPhotoKey;
        touch(updatedAt, updatedBy);
    }

    public void changeStatus(EquipmentStatus status, Instant updatedAt, String updatedBy) {
        this.status = status;
        touch(updatedAt, updatedBy);
    }

    public void markInactive(Instant updatedAt, String updatedBy) {
        changeStatus(EquipmentStatus.INACTIVE, updatedAt, updatedBy);
    }

    public void changeMainPhoto(String key, Instant now, String actor) {
        mainPhotoKey = key;
        touch(now, actor);
    }

    private void touch(Instant updatedAt, String updatedBy) {
        this.updatedAt = updatedAt;
        this.updatedBy = updatedBy;
    }

    public UUID getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getBrand() {
        return brand;
    }

    public String getModel() {
        return model;
    }

    public Integer getYear() {
        return year;
    }

    public EquipmentStatus getStatus() {
        return status;
    }

    public String getMainPhotoKey() {
        return mainPhotoKey;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }
}
