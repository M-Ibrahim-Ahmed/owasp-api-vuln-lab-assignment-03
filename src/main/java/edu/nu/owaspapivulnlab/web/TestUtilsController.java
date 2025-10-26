package edu.nu.owaspapivulnlab.web;

import edu.nu.owaspapivulnlab.config.RateLimitingFilter;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Test-only endpoints to help reset global state between tests.
 * Enabled only when the 'test' profile is active.
 */
@Profile("test")
@RestController
@RequestMapping("/__test")
public class TestUtilsController {

    private final RateLimitingFilter rateLimitingFilter;

    public TestUtilsController(RateLimitingFilter rateLimitingFilter) {
        this.rateLimitingFilter = rateLimitingFilter;
    }

    @PostMapping("/reset-rate-limit")
    public ResponseEntity<?> resetRateLimit() {
        rateLimitingFilter.clearLimiters();
        return ResponseEntity.ok().build();
    }
}
