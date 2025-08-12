package com.ssafy.ssokdak.global.advice;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class ValidationAdvice {
    @ExceptionHandler(org.springframework.web.bind.MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleInvalid(org.springframework.web.bind.MethodArgumentNotValidException ex) {
        var fieldErrors = ex.getBindingResult().getFieldErrors().stream().map(fe -> Map.of(
                "field", fe.getField(),              // 예: chatLogs[chat_...][0].role
                "rejected", String.valueOf(fe.getRejectedValue()),
                "message", fe.getDefaultMessage()
        )).toList();
        return ResponseEntity.badRequest().body(Map.of(
                "error", "validation_failed",
                "details", fieldErrors
        ));
    }

    @ExceptionHandler(org.springframework.http.converter.HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleUnreadable(org.springframework.http.converter.HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest().body(Map.of(
                "error", "unreadable_json",
                "message", ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage() : ex.getMessage()
        ));
    }
}