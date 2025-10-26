package edu.nu.owaspapivulnlab.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity
public class Account {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    private Long ownerUserId;

    @NotBlank
    @Pattern(regexp = "^[A-Z]{2}[0-9]{2}[A-Z0-9]{11,30}$", message = "Invalid IBAN format")
    private String iban;
    
    @NotNull
    @DecimalMin(value = "0.0", inclusive = true)
    @DecimalMax(value = "1000000.0", inclusive = true)
    private Double balance;

    public Account() {}

    public Account(Long id, Long ownerUserId, String iban, Double balance) {
        this.id = id;
        this.ownerUserId = ownerUserId;
        this.iban = iban;
        this.balance = balance;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getOwnerUserId() { return ownerUserId; }
    public void setOwnerUserId(Long ownerUserId) { this.ownerUserId = ownerUserId; }

    public String getIban() { return iban; }
    public void setIban(String iban) { this.iban = iban; }

    public Double getBalance() { return balance; }
    public void setBalance(Double balance) { this.balance = balance; }
}
