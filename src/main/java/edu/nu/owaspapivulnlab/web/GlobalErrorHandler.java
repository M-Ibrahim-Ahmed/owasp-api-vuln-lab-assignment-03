package edu.nu.owaspapivulnlab.web;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import jakarta.validation.ConstraintViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

// FIXED: Enhanced error handling with production-safe responses
@ControllerAdvice
public class GlobalErrorHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalErrorHandler.class);
    
    @Value("${spring.profiles.active:dev}")
    private String activeProfile;
    
    private boolean isProduction() {
        return "prod".equals(activeProfile);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<?> handleAccessDenied(AccessDeniedException e) {
        // Log full details server-side for security monitoring
        log.warn("Access denied: {} - Stack trace: {}", e.getMessage(), e.getStackTrace());
        
        Map<String, String> errorMap = new HashMap<>();
        errorMap.put("error", "Access Denied");
        errorMap.put("message", "You do not have permission to access this resource");
        
        // In production, never expose internal details
        if (!isProduction()) {
            errorMap.put("debug", e.getMessage());
        }
        
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(errorMap);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<?> handleAuthenticationException(AuthenticationException e) {
        // Log authentication failures for security monitoring
        log.warn("Authentication failed: {} - Stack trace: {}", e.getMessage(), e.getStackTrace());
        
        Map<String, String> errorMap = new HashMap<>();
        errorMap.put("error", "Authentication Failed");
        errorMap.put("message", "Invalid credentials or authentication token");
        
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorMap);
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<?> handleRuntimeException(RuntimeException e) {
        // Log full exception for server-side tracking
        log.error("Runtime exception: {} - Stack trace: {}", e.getMessage(), e.getStackTrace());
        
        Map<String, String> errorMap = new HashMap<>();
        errorMap.put("error", "Internal Server Error");
        errorMap.put("message", "An unexpected error occurred");
        
        // In production, never expose internal details
        if (!isProduction()) {
            errorMap.put("debug", e.getMessage());
        }
        
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorMap);
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<?> handleDataAccessException(DataAccessException e) {
        // Log details (stacktrace) for ops to investigate
        log.error("Database error: {} - Stack trace: {}", e.getMessage(), e.getStackTrace());
        
        Map<String, String> errorMap = new HashMap<>();
        errorMap.put("error", "Service Unavailable");
        errorMap.put("message", "A temporary service error occurred. Please try again later.");
        
        // In production, never expose database details
        if (!isProduction()) {
            errorMap.put("debug", e.getMessage());
        }
        
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(errorMap);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleAll(Exception e) {
        // Catch-all: log full exception, but return sanitized message to client
        log.error("Unhandled exception: {} - Stack trace: {}", e.getMessage(), e.getStackTrace());
        
        Map<String, String> errorMap = new HashMap<>();
        errorMap.put("error", "Internal Server Error");
        errorMap.put("message", "An unexpected error occurred");
        
        // In production, never expose internal details
        if (!isProduction()) {
            errorMap.put("debug", e.getMessage());
        }
        
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorMap);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> handleValidationExceptions(MethodArgumentNotValidException ex) {
        // Log validation failure details server-side for monitoring
        log.warn("Validation failed: {} - Field errors: {}", ex.getMessage(), 
                ex.getBindingResult().getFieldErrors().stream()
                    .map(fe -> fe.getField() + "=" + fe.getRejectedValue())
                    .collect(Collectors.toList()));

        Map<String, Object> body = new HashMap<>();
        body.put("error", "Invalid Input");
        
        List<String> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField())
                .collect(Collectors.toList());
        body.put("fields", fieldErrors);
        
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<?> handleConstraintViolation(ConstraintViolationException ex) {
        // Log constraint violations for monitoring
        log.warn("Constraint violation: {} - Violations: {}", ex.getMessage(),
                ex.getConstraintViolations().stream()
                    .map(violation -> violation.getPropertyPath() + "=" + violation.getInvalidValue())
                    .collect(Collectors.toList()));

        Map<String, Object> body = new HashMap<>();
        body.put("error", "Invalid Input");
        body.put("message", "One or more fields violate business rules");
        
        List<String> violationErrors = ex.getConstraintViolations().stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toList());
        body.put("fields", violationErrors);
        
        // In production, don't expose detailed constraint messages
        if (!isProduction()) {
            body.put("details", ex.getConstraintViolations().stream()
                    .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                    .collect(Collectors.toList()));
        }
        
        return ResponseEntity.badRequest().body(body);
    }

}
