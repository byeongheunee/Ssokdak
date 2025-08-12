package com.ssafy.ssokdak.global.exception;


import io.jsonwebtoken.JwtException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.databind.JsonMappingException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Arrays;


import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 1. CustomException 처리 (우리가 정의한 에러)
    @ExceptionHandler(CustomException.class)
    public ResponseEntity<Map<String, Object>> handleCustomException(CustomException e) {
        ErrorCode errorCode = e.getErrorCode();
        Map<String, Object> body = new HashMap<>();
        body.put("status", errorCode.getStatus().value());
        body.put("code", errorCode.getCode());
        body.put("message", errorCode.getMessage());
        return new ResponseEntity<>(body, errorCode.getStatus());
    }

    // 2. 유효성 검증 에러
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationExceptions(MethodArgumentNotValidException ex) {
        Map<String, Object> body = new HashMap<>();
        body.put("status", HttpStatus.BAD_REQUEST.value());
        body.put("code", "INVALID_INPUT");
        StringBuilder msg = new StringBuilder();
        ex.getBindingResult().getFieldErrors().forEach(error -> msg.append(error.getDefaultMessage()).append("; "));
        body.put("message", msg.toString());
        return new ResponseEntity<>(body, HttpStatus.BAD_REQUEST);
    }

    // 3. JWT 관련 예외
    @ExceptionHandler(JwtException.class)
    public ResponseEntity<Map<String, Object>> handleJwtException(JwtException e) {
        Map<String, Object> body = new HashMap<>();
        body.put("status", HttpStatus.UNAUTHORIZED.value());
        body.put("code", "INVALID_TOKEN");
        body.put("message", "유효하지 않은 토큰입니다.");
        return new ResponseEntity<>(body, HttpStatus.UNAUTHORIZED);
    }

    // 4. 그 외 모든 예외 (서버 오류)
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleOtherExceptions(Exception e) {
        log.error("서버 오류: ", e);

        Map<String, Object> body = new HashMap<>();
        body.put("status", HttpStatus.INTERNAL_SERVER_ERROR.value());
        body.put("code", "INTERNAL_ERROR");
        body.put("message", "서버 오류가 발생했습니다.");

        // ✅ prod가 아닐 때는 디버그 정보 응답에 포함
        if (!isProd()) {
            Map<String, Object> debug = new HashMap<>();
            debug.put("exception", e.getClass().getName());
            debug.put("message", e.getMessage());
            // 과하면 부담이니 처음 2KB만 잘라서 내려줌
            String st = stackTraceOf(e);
            debug.put("stacktrace", st.length() > 2048 ? st.substring(0, 2048) + "...(truncated)" : st);
            body.put("debug", debug);
        }
        return new ResponseEntity<>(body, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    // 파라미터 제약(@Validated @RequestParam 등) 위반
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, Object>> handleConstraintViolation(ConstraintViolationException ex) {
        Map<String, Object> body = new HashMap<>();
        body.put("status", HttpStatus.BAD_REQUEST.value());
        body.put("code", "INVALID_INPUT");
        body.put("message", ex.getMessage());
        return new ResponseEntity<>(body, HttpStatus.BAD_REQUEST);
    }

    // JSON 파싱/매핑/본문 읽기 실패 → 400
    @ExceptionHandler({
            JsonParseException.class,
            JsonMappingException.class,
            HttpMessageNotReadableException.class
    })
    public ResponseEntity<Map<String, Object>> handleJsonProblems(Exception ex) {
        Map<String, Object> body = new HashMap<>();
        body.put("status", HttpStatus.BAD_REQUEST.value());
        body.put("code", "INVALID_REQUEST");
        body.put("message", ex.getMessage());
        return new ResponseEntity<>(body, HttpStatus.BAD_REQUEST);
    }

    // 잘못된 인자 → 400
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(IllegalArgumentException ex) {
        Map<String, Object> body = new HashMap<>();
        body.put("status", HttpStatus.BAD_REQUEST.value());
        body.put("code", "BAD_ARGUMENT");
        body.put("message", ex.getMessage());
        return new ResponseEntity<>(body, HttpStatus.BAD_REQUEST);
    }

    @Autowired private Environment env;
    private boolean isProd() {
        return Arrays.asList(env.getActiveProfiles()).contains("prod");
    }
    private String stackTraceOf(Throwable t) {
        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        return sw.toString();
    }
}
