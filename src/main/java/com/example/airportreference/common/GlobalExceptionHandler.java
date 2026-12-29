package com.example.airportreference.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Converts request, domain, and persistence exceptions into consistent
 * {@link ApiError} responses.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Converts Jakarta validation failures into a field-error response.
     *
     * @param exception binding and validation details
     * @param request request that failed validation
     * @return HTTP 400 response containing field messages
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(
            MethodArgumentNotValidException exception,
            HttpServletRequest request
    ) {
        logger.debug("Handling request validation failure: method={}, path={}",
                request.getMethod(), request.getRequestURI());
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError error : exception.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return response(HttpStatus.BAD_REQUEST, "Request validation failed", fieldErrors, request);
    }

    /**
     * Returns field and query-filter errors raised by reference request handling.
     *
     * @param exception validation failure and its field errors
     * @param request request that failed validation
     * @return HTTP 400 response containing the validation details
     */
    @ExceptionHandler(RequestValidationException.class)
    public ResponseEntity<ApiError> handleRequestValidation(
            RequestValidationException exception,
            HttpServletRequest request
    ) {
        logger.debug("Handling reference request validation failure: method={}, path={}",
                request.getMethod(), request.getRequestURI());
        return response(
                HttpStatus.BAD_REQUEST,
                exception.getMessage(),
                exception.getFieldErrors(),
                request
        );
    }

    /**
     * Returns a bad-request response when a JSON body cannot be mapped to its DTO.
     *
     * @param exception invalid payload details
     * @param request request containing the invalid payload
     * @return HTTP 400 response
     */
    @ExceptionHandler(InvalidRequestPayloadException.class)
    public ResponseEntity<ApiError> handleInvalidRequestPayload(
            InvalidRequestPayloadException exception,
            HttpServletRequest request
    ) {
        logger.debug("Handling invalid request payload: method={}, path={}",
                request.getMethod(), request.getRequestURI());
        return response(HttpStatus.BAD_REQUEST, exception.getMessage(), Map.of(), request);
    }

    /**
     * Handles malformed JSON rejected by Spring's message converter.
     *
     * @param request request containing the unreadable body
     * @return HTTP 400 response
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadableRequestBody(HttpServletRequest request) {
        logger.debug("Handling unreadable request body: method={}, path={}",
                request.getMethod(), request.getRequestURI());
        return response(
                HttpStatus.BAD_REQUEST,
                "Request body contains invalid JSON or an unsupported value.",
                Map.of(),
                request
        );
    }

    /**
     * Returns a field-level bad-request response for a missing related record.
     *
     * @param exception invalid reference and associated request field
     * @param request request containing the invalid reference
     * @return HTTP 400 response with the related field error
     */
    @ExceptionHandler(InvalidReferenceException.class)
    public ResponseEntity<ApiError> handleInvalidReference(
            InvalidReferenceException exception,
            HttpServletRequest request
    ) {
        logger.debug("Handling invalid reference: method={}, path={}",
                request.getMethod(), request.getRequestURI());
        return response(
                HttpStatus.BAD_REQUEST,
                exception.getMessage(),
                Map.of(exception.getField(), exception.getMessage()),
                request
        );
    }

    /**
     * Returns a conflict response for a domain-level data conflict.
     *
     * @param exception conflict details
     * @param request request that caused the conflict
     * @return HTTP 409 response
     */
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiError> handleConflict(
            ConflictException exception,
            HttpServletRequest request
    ) {
        logger.debug("Handling request conflict: method={}, path={}",
                request.getMethod(), request.getRequestURI());
        return response(HttpStatus.CONFLICT, exception.getMessage(), Map.of(), request);
    }

    /**
     * Returns a not-found response for an unregistered resource or missing record.
     *
     * @param exception missing resource details
     * @param request request for the missing resource
     * @return HTTP 404 response
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(
            ResourceNotFoundException exception,
            HttpServletRequest request
    ) {
        logger.debug("Handling not-found request: method={}, path={}",
                request.getMethod(), request.getRequestURI());
        return response(HttpStatus.NOT_FOUND, exception.getMessage(), Map.of(), request);
    }

    /**
     * Returns method-not-allowed when a read-only resource rejects a write.
     *
     * @param exception read-only resource details
     * @param request rejected write request
     * @return HTTP 405 response
     */
    @ExceptionHandler(ReferenceResourceNotWritableException.class)
    public ResponseEntity<ApiError> handleReadOnlyResource(
            ReferenceResourceNotWritableException exception,
            HttpServletRequest request
    ) {
        logger.debug("Handling read-only resource request: method={}, path={}",
                request.getMethod(), request.getRequestURI());
        return response(HttpStatus.METHOD_NOT_ALLOWED, exception.getMessage(), Map.of(), request);
    }

    /**
     * Hides database constraint details while reporting a data conflict.
     *
     * @param exception persistence constraint failure
     * @param request request that caused the failure
     * @return HTTP 409 response with a generic conflict message
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDataConflict(
            DataIntegrityViolationException exception,
            HttpServletRequest request
    ) {
        logger.warn("Handling persistence constraint failure: method={}, path={}",
                request.getMethod(), request.getRequestURI());
        return response(
                HttpStatus.CONFLICT,
                "The request conflicts with existing reference data.",
                Map.of(),
                request
        );
    }

    /**
     * Handles invalid query/path values rejected by parameter binding or validation.
     *
     * @param exception binding or constraint failure
     * @param request request containing the invalid parameter
     * @return HTTP 400 response
     */
    @ExceptionHandler({ConstraintViolationException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiError> handleInvalidParameter(
            Exception exception,
            HttpServletRequest request
    ) {
        logger.debug("Handling invalid request parameter: method={}, path={}",
                request.getMethod(), request.getRequestURI());
        return response(HttpStatus.BAD_REQUEST, "One or more request parameters are invalid.", Map.of(), request);
    }

    /**
     * Builds the common error body and applies the supplied HTTP status.
     *
     * @param status status to return
     * @param message human-readable error summary
     * @param fieldErrors field or filter validation messages
     * @param request request used to populate the error path
     * @return response containing an {@link ApiError}
     */
    private ResponseEntity<ApiError> response(
            HttpStatus status,
            String message,
            Map<String, String> fieldErrors,
            HttpServletRequest request
    ) {
        return ResponseEntity.status(status).body(new ApiError(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                fieldErrors,
                request.getRequestURI()
        ));
    }
}
