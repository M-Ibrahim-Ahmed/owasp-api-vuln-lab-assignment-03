package edu.nu.owaspapivulnlab.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity
public class AppUser {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    @NotBlank
    @Pattern(regexp = "^[a-zA-Z0-9]{3,30}$", message = "Username must be alphanumeric and between 3-30 characters")
    private String username;

    @Column(nullable = false)
    @NotBlank
    // Do not enforce complex password rules at the entity level because stored
    // (hashed) values won't match plaintext password regexes; validations for
    // registration input are handled at the DTO/controller level.
    private String password;

    @NotBlank
    @Pattern(regexp = "^(USER|ADMIN)$", message = "Role must be either USER or ADMIN")
    private String role;

    private boolean isAdmin;

    public AppUser() {}

    public AppUser(Long id, String username, String password, String role, boolean isAdmin) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.role = role;
        this.isAdmin = isAdmin;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public boolean isAdmin() { return isAdmin; }
    public void setAdmin(boolean admin) { isAdmin = admin; }
}