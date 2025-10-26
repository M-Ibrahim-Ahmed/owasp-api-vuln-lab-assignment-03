package edu.nu.owaspapivulnlab.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.DecimalMax;

public class TransferRequest {

    @NotNull(message = "From account ID is required")
    @Positive(message = "From account ID must be positive")
    private Long fromAccount;

    @NotNull(message = "To account ID is required")
    @Positive(message = "To account ID must be positive")
    private Long toAccount;

    @NotNull(message = "Transfer amount is required")
    @DecimalMin(value = "0.01", message = "Transfer amount must be at least $0.01")
    @DecimalMax(value = "1000000.0", message = "Transfer amount cannot exceed $1,000,000")
    private Double amount;

    public Long getFromAccount() { return fromAccount; }
    public void setFromAccount(Long fromAccount) { this.fromAccount = fromAccount; }

    public Long getToAccount() { return toAccount; }
    public void setToAccount(Long toAccount) { this.toAccount = toAccount; }

    public Double getAmount() { return amount; }
    public void setAmount(Double amount) { this.amount = amount; }
}
