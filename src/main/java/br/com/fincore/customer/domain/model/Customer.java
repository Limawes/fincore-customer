package br.com.fincore.customer.domain.model;

import java.time.Instant;
import java.util.Objects;

public class Customer {

    private final CustomerId id;
    private final String cpfHash;
    private final CpfHashScheme cpfHashScheme;
    private final String cpfLast4;
    private String fullName;
    private String email;
    private CustomerStatus status;
    private Instant createdAt;
    private Instant updatedAt;

    public Customer(CustomerId id, String cpfHash, CpfHashScheme cpfHashScheme,
                    String cpfLast4, String fullName, String email,
                    CustomerStatus status, Instant createdAt,
                    Instant updatedAt) {
        this.id = id;
        this.cpfHash = cpfHash;
        this.cpfHashScheme = cpfHashScheme;
        this.cpfLast4 = cpfLast4;
        this.fullName = fullName;
        this.email = email;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static Customer create(CustomerId id, String cpfHash, String cpfLast4,
                                  String fullName, String email){
        Instant now = Instant.now();
        return new Customer(id, cpfHash, CpfHashScheme.HMAC_SHA256, cpfLast4,
                fullName, email, CustomerStatus.ACTIVE, now, now);
    }

    public CustomerId getId() {
        return id;
    }

    public String getCpfHash() {
        return cpfHash;
    }

    public CpfHashScheme getCpfHashScheme() {
        return cpfHashScheme;
    }

    public String getCpfLast4() {
        return cpfLast4;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public CustomerStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void block() {
        changeStatus(CustomerStatus.BLOCKED);
    }

    public void changeEmail(String newEmail) {
        updateProfile(fullName, newEmail);
    }

    public void updateProfile(String newFullName, String newEmail) {
        this.fullName = Objects.requireNonNull(newFullName, "Full name cannot be null");
        this.email = Objects.requireNonNull(newEmail, "Email cannot be null");
        this.updatedAt = Instant.now();
    }

    public void changeStatus(CustomerStatus newStatus) {
        CustomerStatus status = Objects.requireNonNull(newStatus, "Status cannot be null");
        if (this.status != status) {
            this.status = status;
            this.updatedAt = Instant.now();
        }
    }
}
