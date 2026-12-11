package com.pse.sob.materialrequest.common;

import java.util.Map;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.security.authentication.BadCredentialsException;

@RestControllerAdvice
class ApiExceptionHandler {
    @ExceptionHandler(BusinessException.class)
    ProblemDetail business(BusinessException error) {
        var result = ProblemDetail.forStatusAndDetail(error.status(), error.getMessage());
        result.setProperty("code", error.code());
        return result;
    }

    @ExceptionHandler(BadCredentialsException.class)
    ProblemDetail credentials() {
        var result = ProblemDetail.forStatusAndDetail(org.springframework.http.HttpStatus.UNAUTHORIZED, "Invalid credentials");
        result.setProperty("code", "UNAUTHENTICATED");
        return result;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail validation(MethodArgumentNotValidException error) {
        var result = ProblemDetail.forStatusAndDetail(org.springframework.http.HttpStatus.BAD_REQUEST, "Please correct the highlighted fields.");
        result.setProperty("code", "VALIDATION_ERROR");
        Map<String, String> fields = new java.util.LinkedHashMap<>();
        error.getBindingResult().getFieldErrors().forEach(field ->
                fields.put(field.getField(), field.getDefaultMessage()));
        result.setProperty("errors", fields);
        return result;
    }
}
