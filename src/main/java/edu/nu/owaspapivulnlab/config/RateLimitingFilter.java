package edu.nu.owaspapivulnlab.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lightweight in-memory rate limiter to avoid external dependencies in this exercise.
 * Limits sensitive endpoints (login/register) to a small number of requests per minute per IP.
 * Not suitable for multi-instance production without a shared store.
 */
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
@Component
public class RateLimitingFilter extends OncePerRequestFilter {

    private final Map<String, SimpleRateLimiter> limiters = new ConcurrentHashMap<>();

    // Exposed for tests to reset limiter state between test methods.
    public void clearLimiters() {
        limiters.clear();
    }

    private SimpleRateLimiter createLimiter() {
        return new SimpleRateLimiter(5, 60); // 5 requests per 60 seconds
    }

    private boolean isSensitiveEndpoint(HttpServletRequest request) {
        String path = request.getRequestURI();
        String method = request.getMethod();
        if (path.startsWith("/api/auth/login") || (path.startsWith("/api/users/register") && "POST".equalsIgnoreCase(method))) {
            return true;
        }
        return false;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) throws ServletException {
        return !isSensitiveEndpoint(request);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String key = request.getRemoteAddr();
        SimpleRateLimiter limiter = limiters.computeIfAbsent(key, k -> createLimiter());

        if (limiter.tryConsume()) {
            filterChain.doFilter(request, response);
        } else {
            response.setStatus(429);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Too many requests - rate limit exceeded\"}");
        }
    }

    // Simple token-bucket like limiter (not perfect but OK for demo/tests)
    private static class SimpleRateLimiter {
        private final int maxTokens;
        private final int refillSeconds;
        private double tokens;
        private long lastRefillEpochSec;

        SimpleRateLimiter(int maxTokens, int refillSeconds) {
            this.maxTokens = maxTokens;
            this.refillSeconds = refillSeconds;
            this.tokens = maxTokens;
            this.lastRefillEpochSec = Instant.now().getEpochSecond();
        }

        synchronized boolean tryConsume() {
            refill();
            if (tokens >= 1) {
                tokens -= 1;
                return true;
            }
            return false;
        }

        private void refill() {
            long now = Instant.now().getEpochSecond();
            long elapsed = now - lastRefillEpochSec;
            if (elapsed <= 0) return;
            double toAdd = (double) elapsed * ((double) maxTokens / refillSeconds);
            if (toAdd > 0) {
                tokens = Math.min(maxTokens, tokens + toAdd);
                lastRefillEpochSec = now;
            }
        }
    }
}
