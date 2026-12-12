package com.xtemplatex.configuration;

import com.xtemplatex.exceptions.AccountLockedException;
import com.xtemplatex.exceptions.GoogleUnauthorizedException;
import com.xtemplatex.exceptions.ResourceNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;


@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Object> handleValidationException(MethodArgumentNotValidException ex) {
        StringBuilder errorMessage = new StringBuilder();

        // Obtener errores de validacion
        ex.getBindingResult().getAllErrors().forEach((e) -> {
            String fieldname = ((FieldError) e).getField();
            String message = e.getDefaultMessage();

            errorMessage.append("Field: ").append(fieldname)
                    .append(" - ").append(message).append(";\n");
        });
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(errorMessage);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Object> handleValidationException(ConstraintViolationException ex) {
        StringBuilder errorMessage = new StringBuilder();

        // Obtener errores de validacion
        ex.getConstraintViolations().forEach((e) -> {
            String fieldName = e.getPropertyPath().toString();
            if (fieldName.contains(".")) {
                fieldName = fieldName.substring(fieldName.indexOf(".") + 1);
            }
            String message = e.getMessage();

            errorMessage.append("Field: ").append(fieldName)
                    .append(" - ").append(message).append(";\n");
        });
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(errorMessage);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Object> handleNotFoundException(ResourceNotFoundException ex,
                                                          HttpServletRequest req) {
        log.warn("Resource not found: {} - Path {}", ex.getMessage(), req.getRequestURI());

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Object> handleTypeMatchException(MethodArgumentTypeMismatchException ex, HttpServletRequest req) {
        String msg = String.format("Invalid type match with %s parameter", ex.getName());
        log.warn("Type mismatch at {}: {}", req.getRequestURI(), msg);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(msg);
    }


    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Object> handleDataIntegrityViolation(DataIntegrityViolationException e, HttpServletRequest req) {
        log.error("Data integrity violation at {}", req.getRequestURI(), e);
        Throwable cause = e.getRootCause();
        if (cause != null && cause.getMessage() != null) {
            String msg = cause.getMessage();
            // MySQL
            boolean mysqlDuplicate = msg.contains("Duplicate entry") && msg.contains("EMAIL");
            // PostgreSQL
            boolean postgresDuplicate = msg.contains("duplicate key") || msg.contains("unique constraint");
            if (mysqlDuplicate || postgresDuplicate) {
                return ResponseEntity.status(HttpStatus.CONFLICT)
                        .body("Email: An account with this email already exists");
            }
        }
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("An internal error occurred");
    }

    @ExceptionHandler(AccountLockedException.class)
    public ResponseEntity<?> handleAccountLockedException(AccountLockedException e, HttpServletRequest req) {
        log.warn("Account locked login attempt at {}", req.getRequestURI());
        return ResponseEntity.status(HttpStatus.LOCKED).body(e.getMessage());
    }

    @ExceptionHandler({BadCredentialsException.class, AuthenticationException.class})
    public ResponseEntity<?> handleAuthenticationException(AuthenticationException e, HttpServletRequest req) {
        log.warn("Authentication failed at {}: {}", req.getRequestURI(), e.getClass().getSimpleName());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid credentials");
    }

    @ExceptionHandler(GoogleUnauthorizedException.class)
    public ResponseEntity<?> handleGoogleUnauthorizedException(GoogleUnauthorizedException e, HttpServletRequest req) {
        log.warn("Google authentication failed at {}", req.getRequestURI());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Unauthorized");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleGeneralException(Exception e, HttpServletRequest req) {
        log.error("Unhandled exception at {} {}", req.getMethod(), req.getRequestURI(), e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("An internal error occurred");
    }
}
