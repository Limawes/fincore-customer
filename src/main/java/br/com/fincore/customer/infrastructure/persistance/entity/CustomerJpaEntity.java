package br.com.fincore.customer.infrastructure.persistance.entity;

import jakarta.persistence.*;
import br.com.fincore.customer.domain.model.CpfHashScheme;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "customers")
public class CustomerJpaEntity {

    @Id
    private UUID id;

    @Column(name = "cpf_hash", nullable = false, unique = true, length = 128)
    private String cpfHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "cpf_hash_scheme", nullable = false, length = 20)
    private CpfHashScheme cpfHashScheme;

    @Column(name = "cpf_last4", length = 4)
    private String cpfLast4;

    @Column(name = "full_name", nullable = false, length = 160)
    private String fullName;

    @Column(name = "email", nullable = false, length = 254)
    private String email;

    @Column(name = "status", nullable = false, length = 30)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    public CustomerJpaEntity(){
    }

    public CustomerJpaEntity(UUID id, String cpfHash, CpfHashScheme cpfHashScheme,
                             String cpfLast4, String fullName, String email,
                             String status, Instant createdAt, Instant updatedAt, Long version) {
        this.id = id;
        this.cpfHash = cpfHash;
        this.cpfHashScheme = cpfHashScheme;
        this.cpfLast4 = cpfLast4;
        this.fullName = fullName;
        this.email = email;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.version = version;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getCpfHash() {
        return cpfHash;
    }

    public void setCpfHash(String cpfHash) {
        this.cpfHash = cpfHash;
    }

    public CpfHashScheme getCpfHashScheme() {
        return cpfHashScheme;
    }

    public void setCpfHashScheme(CpfHashScheme cpfHashScheme) {
        this.cpfHashScheme = cpfHashScheme;
    }

    public String getCpfLast4() {
        return cpfLast4;
    }

    public void setCpfLast4(String cpfLast4) {
        this.cpfLast4 = cpfLast4;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }
}
