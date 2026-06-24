package com.nhnacademy.library.front.api;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = {
        FeedbackAdminController.class,
        FeedbackController.class
})
public class FeedbackApiExceptionHandler {

    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(IllegalArgumentException.class)
    public ApiErrorResponse handleIllegalArgument(
            IllegalArgumentException exception
    ) {
        return ApiErrorResponse.of(
                HttpStatus.BAD_REQUEST,
                exception.getMessage(),
                Map.of()
        );
    }

    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ApiErrorResponse handleValidation(
            MethodArgumentNotValidException exception
    ) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError fieldError
                : exception.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(
                    fieldError.getField(),
                    fieldError.getDefaultMessage()
            );
        }

        return ApiErrorResponse.of(
                HttpStatus.BAD_REQUEST,
                "요청 값이 올바르지 않습니다.",
                errors
        );
    }

    public record ApiErrorResponse(
            int status,
            String error,
            String message,
            Map<String, String> fieldErrors,
            OffsetDateTime timestamp
    ) {
        static ApiErrorResponse of(
                HttpStatus status,
                String message,
                Map<String, String> fieldErrors
        ) {
            return new ApiErrorResponse(
                    status.value(),
                    status.getReasonPhrase(),
                    message,
                    fieldErrors,
                    OffsetDateTime.now()
            );
        }
    }
}
