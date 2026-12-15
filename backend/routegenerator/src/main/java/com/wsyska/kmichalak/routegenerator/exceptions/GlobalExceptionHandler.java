package com.wsyska.kmichalak.routegenerator.exceptions;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleOther(Exception e) {
        if (e instanceof ErrorResponse response) {
            HttpStatusCode status = response.getStatusCode();
            return ResponseEntity.status(status)
                    .headers(response.getHeaders())
                    .body(problem(status, codeFor(status), messageFor(status)));
        }
        if (e instanceof TypeMismatchException) {
            return ResponseEntity.badRequest()
                    .body(problem(HttpStatus.BAD_REQUEST, "BAD_PARAMETER", "Niepoprawna wartość parametru żądania"));
        }
        log.error("Nieoczekiwany błąd podczas obsługi żądania", e);
        return ResponseEntity.internalServerError()
                .body(problem(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Wystąpił nieoczekiwany błąd serwera"));
    }

    private static String codeFor(HttpStatusCode status) {
        return switch (status.value()) {
            case 400 -> "BAD_REQUEST";
            case 404 -> "NOT_FOUND";
            case 405 -> "METHOD_NOT_ALLOWED";
            case 406 -> "NOT_ACCEPTABLE";
            case 415 -> "UNSUPPORTED_MEDIA_TYPE";
            default -> status.is5xxServerError() ? "INTERNAL_ERROR" : "REQUEST_ERROR";
        };
    }

    private static String messageFor(HttpStatusCode status) {
        return switch (status.value()) {
            case 400 -> "Niepoprawne żądanie";
            case 404 -> "Nie znaleziono zasobu";
            case 405 -> "Ta metoda HTTP nie jest obsługiwana pod tym adresem";
            case 406 -> "Nie można zwrócić odpowiedzi w żądanym formacie";
            case 415 -> "Nieobsługiwany typ treści żądania";
            default -> status.is5xxServerError() ? "Wystąpił nieoczekiwany błąd serwera" : "Nie udało się obsłużyć żądania";
        };
    }

    @ExceptionHandler(ApiException.class)
    public ProblemDetail handleApiError(ApiException e) {
        return problem(e.status(), e.code(), e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException e) {
        String detail = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return problem(HttpStatus.BAD_REQUEST, "VALIDATION", "Niepoprawne parametry: " + detail);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleUnreadable(HttpMessageNotReadableException e) {
        RequestTooLargeException tooLarge = findCause(e, RequestTooLargeException.class);
        if (tooLarge != null) {
            return handleTooLarge(tooLarge);
        }
        return problem(HttpStatus.BAD_REQUEST, "BAD_REQUEST_BODY", "Niepoprawny format danych żądania");
    }

    @ExceptionHandler(RequestTooLargeException.class)
    public ProblemDetail handleTooLarge(RequestTooLargeException e) {
        long maxMegabytes = e.maxBytes() / (1024 * 1024);
        return problem(HttpStatus.CONTENT_TOO_LARGE, "PAYLOAD_TOO_LARGE",
                "Żądanie jest za duże, limit to " + maxMegabytes + " MB");
    }

    private static <T extends Throwable> T findCause(Throwable error, Class<T> type) {
        for (Throwable current = error; current != null; current = current.getCause()) {
            if (type.isInstance(current)) {
                return type.cast(current);
            }
        }
        return null;
    }

    public static ProblemDetail problem(HttpStatusCode status, String code, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code);
        return problem;
    }
}
