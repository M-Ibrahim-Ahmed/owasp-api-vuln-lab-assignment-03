package edu.nu.owaspapivulnlab.web;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.constraints.*;
import edu.nu.owaspapivulnlab.dto.AccountDTO;
import edu.nu.owaspapivulnlab.mapper.AccountMapper;
import edu.nu.owaspapivulnlab.model.Account;
import edu.nu.owaspapivulnlab.model.AppUser;
import edu.nu.owaspapivulnlab.repo.AccountRepository;
import edu.nu.owaspapivulnlab.repo.AppUserRepository;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/accounts")
@Validated
public class AccountController {

    private final AccountRepository accounts;
    private final AppUserRepository users;

        // Keep the existing per-account transfer endpoint, but also provide
        // a JSON-based /transfer endpoint that matches the test contract.

    public AccountController(AccountRepository accounts, AppUserRepository users) {
        this.accounts = accounts;
        this.users = users;
    }

    @GetMapping("/{id}/balance")
    public ResponseEntity<AccountDTO> balance(@PathVariable Long id, Authentication auth) {
        AppUser me = users.findByUsername(auth.getName())
            .orElseThrow(() -> new RuntimeException("User not found"));
        Account a = accounts.findById(id)
            .orElseThrow(() -> new RuntimeException("Account not found"));
        
        if (!a.getOwnerUserId().equals(me.getId())) {
            throw new org.springframework.security.access.AccessDeniedException("Not authorized to access this account");
        }
        
        return ResponseEntity.ok(AccountMapper.toDTO(a));
    }

    @PostMapping("/{id}/transfer")
    public ResponseEntity<AccountDTO> transfer(
            @PathVariable @Positive(message = "Account ID must be positive") Long id,
            @RequestParam @DecimalMin(value = "0.01", message = "Transfer amount must be at least $0.01") 
            @DecimalMax(value = "1000000.0", message = "Transfer amount cannot exceed $1,000,000") Double amount,
            Authentication auth) {
        Account a = accounts.findById(id).orElseThrow(() -> new RuntimeException("Account not found"));
        AppUser me = users.findByUsername(auth.getName()).orElseThrow(() -> new RuntimeException("User not found"));
        if (!a.getOwnerUserId().equals(me.getId())) {
            throw new org.springframework.security.access.AccessDeniedException("Not authorized to access this account");
        }
        
        // Additional business rule validation
        if (amount <= 0) {
            throw new IllegalArgumentException("Transfer amount must be positive");
        }
        
        if (a.getBalance() < amount) {
            throw new IllegalArgumentException("Insufficient funds for transfer");
        }
        
        // Check for reasonable transfer limits (additional security)
        if (amount > 100000) {
            throw new IllegalArgumentException("Transfer amount exceeds daily limit");
        }
        
        a.setBalance(a.getBalance() - amount);
        Account updatedAccount = accounts.save(a);
        return ResponseEntity.ok(AccountMapper.toDTO(updatedAccount));
    }

    @PostMapping("/transfer")
    public ResponseEntity<?> transferByDto(@RequestBody @Validated edu.nu.owaspapivulnlab.dto.TransferRequest req,
                                          Authentication auth) {
        // Validate authentication
        AppUser me = users.findByUsername(auth.getName()).orElseThrow(() -> new RuntimeException("User not found"));

        // Additional validation for transfer request
        if (req.getFromAccount().equals(req.getToAccount())) {
            throw new IllegalArgumentException("Cannot transfer to the same account");
        }

        Account from = accounts.findById(req.getFromAccount()).orElseThrow(() -> new RuntimeException("Account not found"));
        Account to = accounts.findById(req.getToAccount()).orElseThrow(() -> new RuntimeException("Destination account not found"));
        
        if (!from.getOwnerUserId().equals(me.getId())) {
            throw new org.springframework.security.access.AccessDeniedException("Not authorized to access this account");
        }

        // Additional business rule validation
        if (req.getAmount() <= 0) {
            throw new IllegalArgumentException("Transfer amount must be positive");
        }
        
        if (from.getBalance() < req.getAmount()) {
            throw new IllegalArgumentException("Insufficient funds for transfer");
        }
        
        // Check for reasonable transfer limits (additional security)
        if (req.getAmount() > 100000) {
            throw new IllegalArgumentException("Transfer amount exceeds daily limit");
        }

        // Perform the transfer
        from.setBalance(from.getBalance() - req.getAmount());
        to.setBalance(to.getBalance() + req.getAmount());
        
        accounts.save(from);
        accounts.save(to);
        
        return ResponseEntity.ok(AccountMapper.toDTO(from));
    }

    @GetMapping("/mine")
    public List<AccountDTO> mine(Authentication auth) {
        AppUser me = users.findByUsername(auth != null ? auth.getName() : "anonymous").orElse(null);
        if (me == null) {
            return Collections.emptyList();
        }
        return accounts.findByOwnerUserId(me.getId()).stream()
            .map(AccountMapper::toDTO)
            .collect(Collectors.toList());
    }
}
