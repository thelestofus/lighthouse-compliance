package com.lighthouse.compliance.platform.web;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
@Slf4j
public class ApiExceptionHandler {

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ProblemDetail> handleApi(ApiException exception, HttpServletRequest request) {
        ResponseEntity.BodyBuilder builder = ResponseEntity.status(exception.status());
        exception.retryAfterSeconds().ifPresent(seconds -> builder.header(HttpHeaders.RETRY_AFTER, String.valueOf(seconds)));
        return builder.body(Problems.of(exception.status(), exception.problemType(), exception.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ProblemDetail> handleDenied(AccessDeniedException exception, HttpServletRequest request) {
        log.atWarn()
                .addKeyValue("operation", "security.authorization")
                .addKeyValue("outcome", "denied")
                .addKeyValue("reason", "insufficient_role")
                .addKeyValue("route", RouteNames.of(request))
                .log("security.denied");
        return problem(HttpStatus.FORBIDDEN, "forbidden", "This operation is not available for the current role.", request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ProblemDetail> handleInvalidBody(MethodArgumentNotValidException exception, HttpServletRequest request) {
        return invalid(exception.getBindingResult().getFieldErrors().stream()
                .map(error -> fieldError(error.getField(), error.getDefaultMessage()))
                .toList(), request);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    ResponseEntity<ProblemDetail> handleInvalidParameters(HandlerMethodValidationException exception,
            HttpServletRequest request) {
        return invalid(exception.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> fieldError(result.getMethodParameter().getParameterName(), error.getDefaultMessage())))
                .toList(), request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ProblemDetail> handleTypeMismatch(MethodArgumentTypeMismatchException exception, HttpServletRequest request) {
        return invalid(List.of(fieldError(exception.getName(), "has an invalid value")), request);
    }

    @ExceptionHandler({
        MissingServletRequestParameterException.class,
        MissingServletRequestPartException.class,
        MultipartException.class,
        HttpMessageNotReadableException.class
    })
    ResponseEntity<ProblemDetail> handleBadRequest(Exception exception, HttpServletRequest request) {
        if (exception instanceof MaxUploadSizeExceededException) {
            return problem(HttpStatus.CONTENT_TOO_LARGE, "payload-too-large", "The upload exceeds the size limit.", request);
        }
        return problem(HttpStatus.BAD_REQUEST, "bad-request", "The request is invalid.", request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ProblemDetail> handleNotFound(NoResourceFoundException exception, HttpServletRequest request) {
        return problem(HttpStatus.NOT_FOUND, "not-found", "The resource does not exist.", request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ProblemDetail> handleMethod(HttpRequestMethodNotSupportedException exception, HttpServletRequest request) {
        return problem(HttpStatus.METHOD_NOT_ALLOWED, "method-not-allowed", "The method is not supported.", request);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ProblemDetail> handleUnexpected(Exception exception, HttpServletRequest request) {
        log.atError()
                .setCause(exception)
                .addKeyValue("operation", "http.unhandled")
                .addKeyValue("outcome", "failed")
                .addKeyValue("route", RouteNames.of(request))
                .addKeyValue("errorClass", exception.getClass().getName())
                .log("http.unhandled");
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "internal", "Unexpected error.", request);
    }

    private static ResponseEntity<ProblemDetail> problem(HttpStatus status, String type, String detail, HttpServletRequest request) {
        return ResponseEntity.status(status).body(Problems.of(status, type, detail, request.getRequestURI()));
    }

    private static ResponseEntity<ProblemDetail> invalid(List<Map<String, String>> errors, HttpServletRequest request) {
        ProblemDetail body = Problems.of(HttpStatus.BAD_REQUEST, "bad-request", "The request is invalid.", request.getRequestURI());
        body.setProperty("errors", errors);
        return ResponseEntity.badRequest().body(body);
    }

    private static Map<String, String> fieldError(String field, String reason) {
        return Map.of("field", String.valueOf(field), "reason", String.valueOf(reason));
    }
}
