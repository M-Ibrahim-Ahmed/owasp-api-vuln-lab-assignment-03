package edu.nu.owaspapivulnlab.config;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

@Configuration
public class SecurityConfig {

    // Prefer environment variable APP_JWT_SECRET if present, otherwise fallback to app.jwt.secret
    @Value("${APP_JWT_SECRET:${app.jwt.secret}}")
    private String secret;

    @Value("${app.jwt.issuer:owasp-api-vuln-lab}")
    private String issuer;

    @Value("${app.jwt.audience:owasp-api-clients}")
    private String audience;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable());
        http.sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
    // Disable anonymous access so requests without valid credentials
    // receive 401 Unauthorized instead of 403 Forbidden.
    http.anonymous(a -> a.disable());

        http.authorizeHttpRequests(reg -> reg
                // Login, H2 console, aur ab user registration ke liye sab ko ijazat dain
                .requestMatchers(org.springframework.security.web.util.matcher.AntPathRequestMatcher.antMatcher("/api/auth/**")).permitAll()
                .requestMatchers(org.springframework.security.web.util.matcher.AntPathRequestMatcher.antMatcher("/h2-console/**")).permitAll()
                // FIX: User registration endpoint par sab ko ijazat dena zaroori hai
                .requestMatchers(org.springframework.security.web.util.matcher.AntPathRequestMatcher.antMatcher(HttpMethod.POST, "/api/users/register")).permitAll()
                // Allow test-only utilities when running tests
                .requestMatchers(org.springframework.security.web.util.matcher.AntPathRequestMatcher.antMatcher("/__test/**")).permitAll()
                // DELETE on users should require ADMIN role
                .requestMatchers(org.springframework.security.web.util.matcher.AntPathRequestMatcher.antMatcher(HttpMethod.DELETE, "/api/users/**")).hasRole("ADMIN")

                // REQUIRE: Protect API endpoints. Only allow the auth endpoints and
                // the registration POST publicly. Admin endpoints require ADMIN role.
                .requestMatchers(org.springframework.security.web.util.matcher.AntPathRequestMatcher.antMatcher("/api/admin/**")).hasRole("ADMIN")
                // task 2. Protect all other /api/** endpoints (requires authentication)
                .requestMatchers(org.springframework.security.web.util.matcher.AntPathRequestMatcher.antMatcher("/api/**")).authenticated()
                .anyRequest().authenticated()
        );

        http.headers(h -> h.frameOptions(f -> f.disable()));

        http.exceptionHandling(e -> e
            .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
            .accessDeniedHandler((request, response, ex) -> {
                response.setStatus(HttpStatus.FORBIDDEN.value());
                response.setContentType("application/json");
                response.getWriter().write("{\"error\":\"Access Denied\",\"message\":\"You do not have permission to access this resource\"}");
            }));

        http.addFilterAt(new JwtFilter(secret, issuer, audience), org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    // JWT Filter with enhanced security validation
    static class JwtFilter extends OncePerRequestFilter {
        private final String secret;
        private final String issuer;
        private final String audience;
        private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(JwtFilter.class);

        JwtFilter(String secret, String issuer, String audience) {
            this.secret = secret;
            this.issuer = issuer;
            this.audience = audience;
        }

        @Override
        protected void doFilterInternal(@org.springframework.lang.NonNull HttpServletRequest request,
                                           @org.springframework.lang.NonNull HttpServletResponse response,
                                           @org.springframework.lang.NonNull FilterChain chain)
                throws ServletException, IOException {
            String auth = request.getHeader("Authorization");
            if (auth != null && auth.startsWith("Bearer ")) {
                String token = auth.substring(7);
                try {
                    // Validate secret key strength before processing
                    if (secret == null || secret.length() < 32) {
                        log.error("JWT secret key is too weak for secure token validation");
                        response.setStatus(HttpStatus.UNAUTHORIZED.value());
                        response.setContentType("application/json");
                        response.getWriter().write("{\"error\":\"Authentication configuration error\"}");
                        return;
                    }

                    byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
                    Claims c = Jwts.parserBuilder()
                            .setSigningKey(Keys.hmacShaKeyFor(keyBytes))
                            .requireIssuer(issuer)
                            .requireAudience(audience)
                            .build()
                            .parseClaimsJws(token)
                            .getBody();

                    // Additional security checks
                    String user = c.getSubject();
                    if (user == null || user.trim().isEmpty()) {
                        log.warn("JWT token has empty or null subject");
                        response.setStatus(HttpStatus.UNAUTHORIZED.value());
                        response.setContentType("application/json");
                        response.getWriter().write("{\"error\":\"Invalid token format\"}");
                        return;
                    }

                    String role = (String) c.get("role");
                    UsernamePasswordAuthenticationToken authn = new UsernamePasswordAuthenticationToken(user, null,
                            role != null ? Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + role)) : Collections.emptyList());
                    SecurityContextHolder.getContext().setAuthentication(authn);
                    
                    log.debug("Successfully authenticated user: {} with role: {}", user, role);
                } catch (io.jsonwebtoken.ExpiredJwtException e) {
                    log.warn("JWT token expired for request to: {}", request.getRequestURI());
                    response.setStatus(HttpStatus.UNAUTHORIZED.value());
                    response.setContentType("application/json");
                    response.getWriter().write("{\"error\":\"Token expired\"}");
                    return;
                } catch (io.jsonwebtoken.security.SignatureException e) {
                    log.warn("JWT signature validation failed for request to: {}", request.getRequestURI());
                    response.setStatus(HttpStatus.UNAUTHORIZED.value());
                    response.setContentType("application/json");
                    response.getWriter().write("{\"error\":\"Invalid token signature\"}");
                    return;
                } catch (io.jsonwebtoken.MalformedJwtException e) {
                    log.warn("Malformed JWT token for request to: {}", request.getRequestURI());
                    response.setStatus(HttpStatus.UNAUTHORIZED.value());
                    response.setContentType("application/json");
                    response.getWriter().write("{\"error\":\"Malformed token\"}");
                    return;
                } catch (JwtException e) {
                    log.warn("JWT validation failed for request to: {} - {}", request.getRequestURI(), e.getMessage());
                    response.setStatus(HttpStatus.UNAUTHORIZED.value());
                    response.setContentType("application/json");
                    response.getWriter().write("{\"error\":\"Invalid or expired token\"}");
                    return;
                }
            }
            chain.doFilter(request, response);
        }
    }
}