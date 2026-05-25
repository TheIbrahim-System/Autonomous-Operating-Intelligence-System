package Future.Jarvis.dtos;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * Standardized Error Response DTO
 *
 * Used for consistent error responses across all endpoints.
 * Provides:
 * - Error code for classification
 * - Human-readable message
 * - Detailed information for debugging
 * - Timestamp for tracking
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponseDto(
        int status,
        String code,
        String message,
        String detail,
        Map<String, Object> errors,
        String path,
        LocalDateTime timestamp
) {
    /**
     * Builder for error responses
     */
    public static ErrorResponseDtoBuilder builder() {
        return new ErrorResponseDtoBuilder();
    }

    public static class ErrorResponseDtoBuilder {
        private int status = 500;
        private String code = "INTERNAL_SERVER_ERROR";
        private String message = "An unexpected error occurred";
        private String detail;
        private Map<String, Object> errors;
        private String path;
        private LocalDateTime timestamp = LocalDateTime.now();

        public ErrorResponseDtoBuilder status(int status) {
            this.status = status;
            return this;
        }

        public ErrorResponseDtoBuilder code(String code) {
            this.code = code;
            return this;
        }

        public ErrorResponseDtoBuilder message(String message) {
            this.message = message;
            return this;
        }

        public ErrorResponseDtoBuilder detail(String detail) {
            this.detail = detail;
            return this;
        }

        public ErrorResponseDtoBuilder errors(Map<String, Object> errors) {
            this.errors = errors;
            return this;
        }

        public ErrorResponseDtoBuilder path(String path) {
            this.path = path;
            return this;
        }

        public ErrorResponseDtoBuilder timestamp(LocalDateTime timestamp) {
            this.timestamp = timestamp;
            return this;
        }

        public ErrorResponseDto build() {
            return new ErrorResponseDto(status, code, message, detail, errors, path, timestamp);
        }
    }

    /**
     * Error codes for common error types
     */
    public static class ErrorCode {
        public static final String AUTHENTICATION_FAILED = "AUTHENTICATION_FAILED";
        public static final String AUTHORIZATION_FAILED = "AUTHORIZATION_FAILED";
        public static final String NOT_FOUND = "NOT_FOUND";
        public static final String VALIDATION_ERROR = "VALIDATION_ERROR";
        public static final String CONFLICT = "CONFLICT";
        public static final String RATE_LIMIT_EXCEEDED = "RATE_LIMIT_EXCEEDED";
        public static final String INTERNAL_SERVER_ERROR = "INTERNAL_SERVER_ERROR";
        public static final String SERVICE_UNAVAILABLE = "SERVICE_UNAVAILABLE";
        public static final String INVALID_REQUEST = "INVALID_REQUEST";
        public static final String RESOURCE_EXHAUSTED = "RESOURCE_EXHAUSTED";
    }
}

