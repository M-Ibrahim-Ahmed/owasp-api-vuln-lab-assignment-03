package edu.nu.owaspapivulnlab.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import edu.nu.owaspapivulnlab.model.AppUser;

import java.util.List;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    Optional<AppUser> findByUsername(String username);

    // VULNERABILITY(API9: Improper Inventory/SQLi exemplar using JPQL concatenation via SpEL workaround in controller)
    // NOTE: AppUser model doesn't declare an `email` field. Keep search safe by
    // only searching on `username` to avoid invalid JPQL that breaks application
    // context loading during tests.
    @Query("select u from AppUser u where u.username like %?1%")
    List<AppUser> search(String q);
}
