package edu.nu.owaspapivulnlab.config;

import edu.nu.owaspapivulnlab.model.AppUser;
import edu.nu.owaspapivulnlab.model.Account;
import edu.nu.owaspapivulnlab.repo.AppUserRepository;
import edu.nu.owaspapivulnlab.repo.AccountRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {
    private final AppUserRepository userRepository;
    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(AppUserRepository userRepository, AccountRepository accountRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        // FIX: Check if users already exist to prevent UNIQUE constraint errors during tests
        if (userRepository.count() == 0) {
            // FIX: HASH passwords for seeded users
            // Create basic seeded users. Alice is a normal USER (not admin) to
            // match tests which expect alice to be a non-admin account.
            AppUser u1 = new AppUser();
            u1.setUsername("alice");
            u1.setPassword(passwordEncoder.encode("alice123"));
            u1.setRole("USER");
            u1.setAdmin(false);

            AppUser u2 = new AppUser();
            u2.setUsername("bob");
            u2.setPassword(passwordEncoder.encode("bob123")); // <-- HASHED (match tests)
            u2.setRole("USER");
            u2.setAdmin(false);

            userRepository.save(u1);
            userRepository.save(u2);

            // Create simple accounts for seeded users so tests can exercise ownership checks
            Account a1 = new Account();
            a1.setOwnerUserId(u1.getId());
            a1.setIban("GB82WEST12345698765432");
            a1.setBalance(100.0);

            Account a2 = new Account();
            a2.setOwnerUserId(u2.getId());
            a2.setIban("GB82WEST12345698765433");
            a2.setBalance(200.0);

            accountRepository.save(a1);
            accountRepository.save(a2);
        }
    }
}