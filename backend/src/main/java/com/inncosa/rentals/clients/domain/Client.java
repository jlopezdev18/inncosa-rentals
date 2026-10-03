package com.inncosa.rentals.clients.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "clients")
public class Client {

    @Id
    private UUID id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "identity_number", nullable = false, length = 30)
    private String identityNumber;

    @Column(nullable = false, length = 30)
    private String phone;

    @Column(length = 500)
    private String address;

    @Column(length = 30)
    private String rtn;

    @Column(length = 254)
    private String email;

    @Column(length = 2000)
    private String notes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "created_by", nullable = false, length = 120)
    private String createdBy;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "updated_by", nullable = false, length = 120)
    private String updatedBy;

    protected Client() {
    }

    public static Client create(String name, String identityNumber, String phone, String address,
            String rtn, String email, String notes, Instant now, String user) {
        Client client = new Client();
        client.id = UUID.randomUUID();
        client.createdAt = now;
        client.createdBy = user;
        client.updateDetails(name, identityNumber, phone, address, rtn, email, notes, now, user);
        return client;
    }

    public void updateDetails(String name, String identityNumber, String phone, String address,
            String rtn, String email, String notes, Instant now, String user) {
        this.name = name;
        this.identityNumber = identityNumber;
        this.phone = phone;
        this.address = address;
        this.rtn = rtn;
        this.email = email;
        this.notes = notes;
        this.updatedAt = now;
        this.updatedBy = user;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getIdentityNumber() { return identityNumber; }
    public String getPhone() { return phone; }
    public String getAddress() { return address; }
    public String getRtn() { return rtn; }
    public String getEmail() { return email; }
    public String getNotes() { return notes; }
    public Instant getCreatedAt() { return createdAt; }
    public String getCreatedBy() { return createdBy; }
    public Instant getUpdatedAt() { return updatedAt; }
    public String getUpdatedBy() { return updatedBy; }
}
