package edu.nu.owaspapivulnlab.web;

import edu.nu.owaspapivulnlab.model.AppUser;
import edu.nu.owaspapivulnlab.repo.AppUserRepository;
import edu.nu.owaspapivulnlab.service.JwtService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@Validated
public class AuthController {
    private final AppUserRepository users;
    private final JwtService jwt;
    // FIX: Password Security - Add PasswordEncoder field
    private final PasswordEncoder passwordEncoder;

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    // FIX: Password Security - Inject PasswordEncoder via constructor
    public AuthController(AppUserRepository users, JwtService jwt, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.jwt = jwt;
        this.passwordEncoder = passwordEncoder;
    }

    public static class LoginReq {
        @NotBlank(message = "Username is required")
        @Pattern(regexp = "^[a-zA-Z0-9]{3,30}$", message = "Username must be alphanumeric and between 3-30 characters")
        private String username;

    @NotBlank(message = "Password is required")
    // Allow a wide range of passwords for login requests so tests can attempt logins
    // Registration still enforces stronger password rules via its own DTO.
    @Size(min = 1, max = 100, message = "Password must be between 1 and 100 characters")
        private String password;

        public LoginReq() {}

        public LoginReq(String username, String password) {
            this.username = username;
            this.password = password;
        }

        public String username() { return username; }
        public String password() { return password; }

        public void setUsername(String username) { this.username = username; }
        public void setPassword(String password) { this.password = password; }
    }

    public static class TokenRes {
        private String token;

        public TokenRes() {}

        public TokenRes(String token) {
            this.token = token;
        }

        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody @Valid LoginReq req) {
        // VULNERABILITY(API2: Broken Authentication): plaintext password check
        AppUser user = users.findByUsername(req.username()).orElse(null);

        // FIX: Password Security - Use BCrypt's "matches" for secure comparison
        // Yeh function user ke diye gaye aam password ko database ke hashed password se compare karta hai.
        boolean matches = user != null && passwordEncoder.matches(req.password(), user.getPassword());
        if (user != null) {
            log.info("Login attempt for {}: storedPassword='{}', matches={}", req.username(), user.getPassword(), matches);
        } else {
            log.info("Login attempt for {}: user not found", req.username());
        }

        if (matches) {
            Map<String, Object> claims = new HashMap<>();
            claims.put("role", user.getRole());
            claims.put("isAdmin", user.isAdmin()); // VULN: trusts client-side role later
            String token = jwt.issue(user.getUsername(), claims);
            return ResponseEntity.ok(new TokenRes(token));
        }

        Map<String, String> error = new HashMap<>();
        error.put("error", "invalid credentials");
        return ResponseEntity.status(401).body(error);
    }
}