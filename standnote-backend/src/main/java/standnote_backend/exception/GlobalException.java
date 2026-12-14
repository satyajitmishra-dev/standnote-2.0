package standnote_backend.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import standnote_backend.billing.exception.QuotaExceededException;
import standnote_backend.dtos.exception.ExceptionResponse;
import standnote_backend.dtos.exception.ValidationException;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalException {

    @ExceptionHandler(EmailAlreadyExistsException.class)
    public ResponseEntity<ExceptionResponse> handleEmailAlreadyExists(EmailAlreadyExistsException ex, HttpServletRequest request) {
        log.warn("Registration rejected due to duplicate email on path {}: {}", request.getRequestURI(), ex.getMessage());
        Map<String, String> fieldErrors = Map.of("email", "This email is already registered.");
        ExceptionResponse response = ExceptionResponse.builder()
                .success(false)
                .status(HttpStatus.CONFLICT.value())
                .errorCode("EMAIL_ALREADY_EXISTS")
                .message(ex.getMessage() != null ? ex.getMessage() : "An account with this email already exists. Please log in or use another email.")
                .fieldErrors(fieldErrors)
                .timestamp(LocalDateTime.now())
                .error(HttpStatus.CONFLICT.getReasonPhrase())
                .path(request.getRequestURI())
                .build();
        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ExceptionResponse> handleDataIntegrityViolation(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("Database integrity violation on path {}: {}", request.getRequestURI(), ex.getMessage());
        String msg = ex.getMessage() != null ? ex.getMessage().toLowerCase() : "";
        if (msg.contains("email") || msg.contains("users_email") || msg.contains("uk_users_email") || msg.contains("idx_users_email_lower")) {
            Map<String, String> fieldErrors = Map.of("email", "This email is already registered.");
            ExceptionResponse response = ExceptionResponse.builder()
                    .success(false)
                    .status(HttpStatus.CONFLICT.value())
                    .errorCode("EMAIL_ALREADY_EXISTS")
                    .message("An account with this email already exists. Please log in or use another email.")
                    .fieldErrors(fieldErrors)
                    .timestamp(LocalDateTime.now())
                    .error(HttpStatus.CONFLICT.getReasonPhrase())
                    .path(request.getRequestURI())
                    .build();
            return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
        }

        ExceptionResponse response = ExceptionResponse.builder()
                .success(false)
                .status(HttpStatus.CONFLICT.value())
                .errorCode("DATA_INTEGRITY_VIOLATION")
                .message("Operation could not be completed due to a database constraint conflict.")
                .fieldErrors(Collections.emptyMap())
                .timestamp(LocalDateTime.now())
                .error(HttpStatus.CONFLICT.getReasonPhrase())
                .path(request.getRequestURI())
                .build();
        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ExceptionResponse> handleApiException(ApiException ex, HttpServletRequest request) {
        String errorCode = ex.getErrorCode() != null
                ? ex.getErrorCode()
                : (ex.getStatus() == HttpStatus.CONFLICT ? "EMAIL_ALREADY_EXISTS" : "API_ERROR_" + ex.getStatus().value());
        Map<String, String> fieldErrors = ex.getStatus() == HttpStatus.CONFLICT && "EMAIL_ALREADY_EXISTS".equals(errorCode)
                ? Map.of("email", "This email is already registered.")
                : Collections.emptyMap();

        ExceptionResponse response = ExceptionResponse.builder()
                .success(false)
                .status(ex.getStatus().value())
                .errorCode(errorCode)
                .message(ex.getMessage())
                .fieldErrors(fieldErrors)
                .timestamp(LocalDateTime.now())
                .error(ex.getStatus().getReasonPhrase())
                .path(request.getRequestURI())
                .build();
        return ResponseEntity.status(ex.getStatus()).body(response);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ValidationException> handleValidationException(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> fieldErrors = new HashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(error.getField(), error.getDefaultMessage());
        }

        ValidationException response = new ValidationException(
                LocalDateTime.now(),
                HttpStatus.BAD_REQUEST.value(),
                HttpStatus.BAD_REQUEST.getReasonPhrase(),
                "Please correct the highlighted fields.",
                request.getRequestURI(),
                fieldErrors
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(org.springframework.http.converter.HttpMessageNotReadableException.class)
    public ResponseEntity<ExceptionResponse> handleHttpMessageNotReadable(org.springframework.http.converter.HttpMessageNotReadableException ex, HttpServletRequest request) {
        log.debug("Malformed request body on path {}: {}", request.getRequestURI(), ex.getMessage());
        ExceptionResponse response = ExceptionResponse.builder()
                .success(false)
                .status(HttpStatus.BAD_REQUEST.value())
                .errorCode("MALFORMED_REQUEST")
                .message("Malformed JSON request body or invalid field value.")
                .fieldErrors(Collections.emptyMap())
                .timestamp(LocalDateTime.now())
                .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .path(request.getRequestURI())
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ExceptionResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        String paramName = ex.getName() != null ? ex.getName() : "parameter";
        ExceptionResponse response = ExceptionResponse.builder()
                .success(false)
                .status(HttpStatus.BAD_REQUEST.value())
                .errorCode("INVALID_PARAMETER")
                .message("Invalid value for parameter '" + paramName + "'.")
                .fieldErrors(Collections.emptyMap())
                .timestamp(LocalDateTime.now())
                .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .path(request.getRequestURI())
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler({MissingServletRequestParameterException.class, MissingServletRequestPartException.class})
    public ResponseEntity<ExceptionResponse> handleMissingParameter(Exception ex, HttpServletRequest request) {
        ExceptionResponse response = ExceptionResponse.builder()
                .success(false)
                .status(HttpStatus.BAD_REQUEST.value())
                .errorCode("MISSING_PARAMETER")
                .message("Required request parameter or file part is missing.")
                .fieldErrors(Collections.emptyMap())
                .timestamp(LocalDateTime.now())
                .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .path(request.getRequestURI())
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ExceptionResponse> handleMaxUploadSize(MaxUploadSizeExceededException ex, HttpServletRequest request) {
        ExceptionResponse response = ExceptionResponse.builder()
                .success(false)
                .status(HttpStatus.CONTENT_TOO_LARGE.value())
                .errorCode("PAYLOAD_TOO_LARGE")
                .message("Uploaded file exceeds the maximum allowed size.")
                .fieldErrors(Collections.emptyMap())
                .timestamp(LocalDateTime.now())
                .error(HttpStatus.CONTENT_TOO_LARGE.getReasonPhrase())
                .path(request.getRequestURI())
                .build();
        return ResponseEntity.status(HttpStatus.CONTENT_TOO_LARGE).body(response);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ExceptionResponse> handleNoResourceFound(NoResourceFoundException ex, HttpServletRequest request) {
        ExceptionResponse response = ExceptionResponse.builder()
                .success(false)
                .status(HttpStatus.NOT_FOUND.value())
                .errorCode("RESOURCE_NOT_FOUND")
                .message("Requested endpoint or resource was not found.")
                .fieldErrors(Collections.emptyMap())
                .timestamp(LocalDateTime.now())
                .error(HttpStatus.NOT_FOUND.getReasonPhrase())
                .path(request.getRequestURI())
                .build();
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ExceptionResponse> handleBadCredentials(BadCredentialsException ex, HttpServletRequest request) {
        ExceptionResponse response = ExceptionResponse.builder()
                .success(false)
                .status(HttpStatus.UNAUTHORIZED.value())
                .errorCode("INVALID_CREDENTIALS")
                .message("Invalid email or password")
                .fieldErrors(Collections.emptyMap())
                .timestamp(LocalDateTime.now())
                .error(HttpStatus.UNAUTHORIZED.getReasonPhrase())
                .path(request.getRequestURI())
                .build();
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ExceptionResponse> handleAuthenticationException(AuthenticationException ex, HttpServletRequest request) {
        ExceptionResponse response = ExceptionResponse.builder()
                .success(false)
                .status(HttpStatus.UNAUTHORIZED.value())
                .errorCode("UNAUTHORIZED")
                .message("Authentication failed")
                .fieldErrors(Collections.emptyMap())
                .timestamp(LocalDateTime.now())
                .error(HttpStatus.UNAUTHORIZED.getReasonPhrase())
                .path(request.getRequestURI())
                .build();
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }

    @ExceptionHandler(QuotaExceededException.class)
    public ResponseEntity<ExceptionResponse> handleQuotaExceeded(QuotaExceededException ex, HttpServletRequest request) {
        log.warn("Subscription quota/entitlement restriction on path {}: code={}, message={}",
                request.getRequestURI(), ex.getErrorCode(), ex.getMessage());
        ExceptionResponse response = ExceptionResponse.builder()
                .success(false)
                .status(ex.getStatus().value())
                .errorCode(ex.getErrorCode())
                .message(ex.getMessage())
                .fieldErrors(Collections.emptyMap())
                .details(ex.getDetails())
                .upgradeAvailable(ex.isUpgradeAvailable())
                .recommendedPlan(ex.getRecommendedPlan())
                .actionUrl(ex.getActionUrl())
                .timestamp(LocalDateTime.now())
                .error(ex.getStatus().getReasonPhrase())
                .path(request.getRequestURI())
                .build();
        return ResponseEntity.status(ex.getStatus()).body(response);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ExceptionResponse> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        ExceptionResponse response = ExceptionResponse.builder()
                .success(false)
                .status(HttpStatus.FORBIDDEN.value())
                .errorCode("ACCESS_DENIED")
                .message("Access denied")
                .fieldErrors(Collections.emptyMap())
                .timestamp(LocalDateTime.now())
                .error(HttpStatus.FORBIDDEN.getReasonPhrase())
                .path(request.getRequestURI())
                .build();
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ExceptionResponse> handleGeneralException(Exception ex, HttpServletRequest request) {
        log.error("Unhandled internal server error occurred on path: {}", request.getRequestURI(), ex);
        ExceptionResponse response = ExceptionResponse.builder()
                .success(false)
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .errorCode("INTERNAL_SERVER_ERROR")
                .message("Something went wrong. Please try again later.")
                .fieldErrors(Collections.emptyMap())
                .timestamp(LocalDateTime.now())
                .error(HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase())
                .path(request.getRequestURI())
                .build();
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
}
