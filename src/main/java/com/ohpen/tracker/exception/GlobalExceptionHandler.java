    package com.ohpen.tracker.exception;

    import com.ohpen.tracker.dto.ErrorResponse;
    import io.micrometer.tracing.Tracer;
    import jakarta.servlet.http.HttpServletRequest;
    import org.slf4j.Logger;
    import org.slf4j.LoggerFactory;
    import org.springframework.http.HttpStatus;
    import org.springframework.http.ResponseEntity;
    import org.springframework.http.converter.HttpMessageNotReadableException;
    import org.springframework.web.bind.MethodArgumentNotValidException;
    import org.springframework.web.bind.MissingServletRequestParameterException;
    import org.springframework.web.bind.annotation.ExceptionHandler;
    import org.springframework.web.bind.annotation.RestControllerAdvice;
    import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

    import java.util.List;
    import java.util.Optional;

    @RestControllerAdvice
    public class GlobalExceptionHandler {

        private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
        private final Tracer tracer;

        public GlobalExceptionHandler(Tracer tracer) {
            this.tracer = tracer;
        }

        @ExceptionHandler(ConfigChangeNotFoundException.class)
        public ResponseEntity<ErrorResponse> handleNotFound(ConfigChangeNotFoundException ex, HttpServletRequest request) {
            log.warn("Config change not found: {}", ex.getId());
            ErrorResponse response = ErrorResponse.of(
                    HttpStatus.NOT_FOUND.value(),
                    "Not Found",
                    ex.getMessage(),
                    request.getRequestURI(),
                    getTraceId()
            );
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }

        @ExceptionHandler(InvalidStateTransitionException.class)
        public ResponseEntity<ErrorResponse> handleInvalidStateTransition(InvalidStateTransitionException ex, HttpServletRequest request) {
            log.warn("Invalid state transition: {}", ex.getMessage());
            ErrorResponse response = ErrorResponse.of(
                    HttpStatus.CONFLICT.value(),
                    "Conflict",
                    ex.getMessage(),
                    request.getRequestURI(),
                    getTraceId()
            );
            return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
        }

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ErrorResponse> handleValidationErrors(MethodArgumentNotValidException ex, HttpServletRequest request) {
            log.warn("Validation failed: {}", ex.getMessage());
            List<ErrorResponse.FieldError> fieldErrors = ex.getBindingResult()
                    .getFieldErrors()
                    .stream()
                    .map(error -> new ErrorResponse.FieldError(
                            error.getField(),
                            error.getDefaultMessage(),
                            error.getRejectedValue()
                    ))
                    .toList();
            ErrorResponse response = ErrorResponse.withFieldErrors(
                    HttpStatus.BAD_REQUEST.value(),
                    "Validation Failed",
                    "One or more fields have validation errors",
                    request.getRequestURI(),
                    getTraceId(),
                    fieldErrors
            );
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        @ExceptionHandler(MissingServletRequestParameterException.class)
        public ResponseEntity<ErrorResponse> handleMissingParams(MissingServletRequestParameterException ex, HttpServletRequest request) {
            log.warn("Missing parameter: {}", ex.getParameterName());
            ErrorResponse response = ErrorResponse.of(
                    HttpStatus.BAD_REQUEST.value(),
                    "Bad Request",
                    String.format("Required parameter '%s' is missing", ex.getParameterName()),
                    request.getRequestURI(),
                    getTraceId()
            );
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        @ExceptionHandler(MethodArgumentTypeMismatchException.class)
        public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
            log.warn("Type mismatch for parameter '{}': {}", ex.getName(), ex.getValue());
            String message = String.format("Invalid value '%s' for parameter '%s'", ex.getValue(), ex.getName());
            if (ex.getRequiredType() != null && ex.getRequiredType().isEnum()) {
                Object[] enumConstants = ex.getRequiredType().getEnumConstants();
                message += ". Allowed values: " + java.util.Arrays.toString(enumConstants);
            }
            ErrorResponse response = ErrorResponse.of(
                    HttpStatus.BAD_REQUEST.value(),
                    "Bad Request",
                    message,
                    request.getRequestURI(),
                    getTraceId()
            );
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        @ExceptionHandler(HttpMessageNotReadableException.class)
        public ResponseEntity<ErrorResponse> handleMalformedJson(HttpMessageNotReadableException ex, HttpServletRequest request) {
            log.warn("Malformed JSON request: {}", ex.getMessage());
            ErrorResponse response = ErrorResponse.of(
                    HttpStatus.BAD_REQUEST.value(),
                    "Bad Request",
                    "Malformed JSON request body",
                    request.getRequestURI(),
                    getTraceId()
            );
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        @ExceptionHandler(IllegalArgumentException.class)
        public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException ex, HttpServletRequest request) {
            log.warn("Illegal argument: {}", ex.getMessage());
            ErrorResponse response = ErrorResponse.of(
                    HttpStatus.BAD_REQUEST.value(),
                    "Bad Request",
                    ex.getMessage(),
                    request.getRequestURI(),
                    getTraceId()
            );
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        @ExceptionHandler(Exception.class)
        public ResponseEntity<ErrorResponse> handleGenericException(Exception ex, HttpServletRequest request) {
            log.error("Unexpected error occurred", ex);
            ErrorResponse response = ErrorResponse.of(
                    HttpStatus.INTERNAL_SERVER_ERROR.value(),
                    "Internal Server Error",
                    "An unexpected error occurred. Please try again later.",
                    request.getRequestURI(),
                    getTraceId()
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }

        private String getTraceId() {
            return Optional.ofNullable(tracer.currentSpan())
                    .map(span -> span.context().traceId())
                    .orElse("unknown");
        }
    }
