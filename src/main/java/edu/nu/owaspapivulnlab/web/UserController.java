package edu.nu.owaspapivulnlab.web;

import edu.nu.owaspapivulnlab.dto.UserDTO;
import edu.nu.owaspapivulnlab.dto.UserRegistrationRequest;
import edu.nu.owaspapivulnlab.mapper.UserMapper;
import edu.nu.owaspapivulnlab.model.AppUser;
import edu.nu.owaspapivulnlab.repo.AppUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import java.util.Map;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserController(AppUserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping
    public List<UserDTO> getAllUsers() {
        return userRepository.findAll().stream()
                .map(UserMapper::toDTO)
                .collect(Collectors.toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserDTO> getUserById(@PathVariable @Positive(message = "User ID must be positive") Long id) {
        return userRepository.findById(id)
                .map(UserMapper::toDTO)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

        @DeleteMapping("/{id}")
        public ResponseEntity<?> deleteUser(@PathVariable @Positive(message = "User ID must be positive") Long id) {
            // Additional validation - check if user exists before deletion
            if (!userRepository.existsById(id)) {
                return ResponseEntity.notFound().build();
            }
            
            userRepository.deleteById(id);
            return ResponseEntity.ok().build();
        }

    @PostMapping("/register")
    public ResponseEntity<?> createUser(@Valid @RequestBody UserRegistrationRequest req) {
        // Additional server-side validation
        if (req.getUsername() == null || req.getUsername().trim().isEmpty()) {
            Map<String, Object> body = new java.util.HashMap<>();
            body.put("error", "Invalid Input");
            body.put("message", "Username is required");
            body.put("fields", java.util.List.of("username"));
            return ResponseEntity.badRequest().body(body);
        }
        
        // Check if username already exists
        if (userRepository.findByUsername(req.getUsername()).isPresent()) {
            Map<String, Object> body = new java.util.HashMap<>();
            body.put("error", "Invalid Input");
            body.put("message", "Username already exists");
            body.put("fields", java.util.List.of("username"));
            return ResponseEntity.badRequest().body(body);
        }
        
        // Enhanced password validation - only for passwords >= 6 characters
        String pw = req.getPassword() == null ? "" : req.getPassword();
        if (pw.length() >= 6 && !pw.matches(".*\\d.*")) {
            Map<String, Object> body = new java.util.HashMap<>();
            body.put("error", "Invalid Input");
            body.put("fields", java.util.List.of("password"));
            return ResponseEntity.badRequest().body(body);
        }

        AppUser user = new AppUser();
        user.setUsername(req.getUsername().trim());
        // Always assign role on server side and hash password
        user.setRole("USER");
        user.setAdmin(false);
        user.setPassword(passwordEncoder.encode(pw));
        AppUser savedUser = userRepository.save(user);
        return ResponseEntity.status(HttpStatus.CREATED).body(UserMapper.toDTO(savedUser));
    }
}