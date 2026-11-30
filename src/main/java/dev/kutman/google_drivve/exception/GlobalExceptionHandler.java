package dev.kutman.google_drivve.exception;

import dev.kutman.google_drivve.dto.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // Ловим наши кастомные исключения И ошибки базы данных (дубликаты)
    @ExceptionHandler({EmailAlreadyExistsException.class, UsernameAlreadyExistsException.class,
            DataIntegrityViolationException.class})
    public ResponseEntity<ApiError> handleConflict(RuntimeException exception, HttpServletRequest request) {
        String message = "A record with the same unique value already exists";
        Map<String, String> errors = new LinkedHashMap<>();

        // Если это ошибка от Базы Данных, попробуем вытащить имя поля
        if (exception instanceof DataIntegrityViolationException ex) {
            String dbMessage = ex.getMessage();
            if (dbMessage != null) {
                if (dbMessage.contains("email")) {
                    errors.put("email", "This email is already taken");
                    message = "Email conflict";
                } else if (dbMessage.contains("username")) {
                    errors.put("username", "This username is already taken");
                    message = "Username conflict";
                }
            }
        } else {
            // Если это наше кастомное исключение (хотя мы их удалили из сервиса, но пусть останется для надежности)
            message = exception.getMessage();
        }

        return build(HttpStatus.CONFLICT, message, request, errors);
    }

    @ExceptionHandler({InvalidCredentialsException.class, InvalidRefreshTokenException.class})
    public ResponseEntity<ApiError> handleUnauthorized(RuntimeException exception, HttpServletRequest request) {
        return build(HttpStatus.UNAUTHORIZED, exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(RuntimeException exception, HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, exception.getMessage(), request, Map.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(
            MethodArgumentNotValidException exception,
            HttpServletRequest request
    ) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError fieldError : exception.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
        }
        return build(HttpStatus.BAD_REQUEST, "Request validation failed", request, errors);
    }

    private ResponseEntity<ApiError> build(
            HttpStatus status,
            String message,
            HttpServletRequest request,
            Map<String, String> validationErrors
    ) {
        ApiError body = new ApiError(
                Instant.now(),
                status.value(), // а это возвращает 500 или 403 я хз.
                status.getReasonPhrase(), // возвращает стандартное описание кода ошибки типа 400 - bad request 401 -unauthorized
                message,
                request.getRequestURI(),// Request URI: /auth/login 👈 Вот это оно.
                validationErrors // кароче тут ключ значение если про email то там скажется про email : "this email is already taken"
        );
        // а эт что делает
        return ResponseEntity.status(status).body(body);
    }
}