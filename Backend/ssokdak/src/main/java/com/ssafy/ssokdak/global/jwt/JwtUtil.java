package com.ssafy.ssokdak.global.jwt;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;

@Slf4j
@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secretKeyRaw;

    @Value("${jwt.access-expiration-ms}")   // 1시간 (ms)
    private long accessExpirationMs;

    @Value("${jwt.refresh-expiration-ms}") // 7일 (ms)
    private long refreshExpirationMs;

    private Key secretKey;

    private static final String TOKEN_TYPE = "Bearer ";

    @PostConstruct
    public void init() {
        this.secretKey = Keys.hmacShaKeyFor(secretKeyRaw.getBytes(StandardCharsets.UTF_8));
        log.info("JWT SecretKey initialized successfully");
    }


    // AccessToken 생성
    public String generateAccessToken(String email) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + accessExpirationMs);

        String token = Jwts.builder()
                .setSubject(email)
                .setIssuedAt(now)
                .setExpiration(expiry)
                .signWith(secretKey, SignatureAlgorithm.HS256)
                .compact();

        log.debug("Access token generated for user: {}", email);
        return token;
    }

    // RefreshToken 생성
    public String generateRefreshToken(String email) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + refreshExpirationMs);

        String token = Jwts.builder()
                .setSubject(email)
                .setIssuedAt(now)
                .setExpiration(expiry)
                .signWith(secretKey, SignatureAlgorithm.HS256)
                .compact();

        log.debug("Refresh token generated for user: {}", email);
        return token;
    }

    // 토큰 유효성 검증
    public boolean validateToken(String token) {
        try {
            String cleanToken = extractToken(token);
            Jwts.parserBuilder()
                    .setSigningKey(secretKey)
                    .build()
                    .parseClaimsJws(cleanToken);
            return true;
        } catch (ExpiredJwtException e) {
            log.warn("Token expired: {}", e.getMessage());
            return false;
        } catch (JwtException e) {
            log.warn("Invalid token: {}", e.getMessage());
            return false;
        } catch (Exception e) {
            log.error("Token validation error: {}", e.getMessage());
            return false;
        }
    }


    // 토큰에서 이메일(subject) 추출
    public String getEmailFromToken(String token) {
        try {
            Claims claims = getClaimsFromToken(token);
            return claims.getSubject();
        } catch (Exception e) {
            log.error("Failed to extract email from token: {}", e.getMessage());
            throw new JwtException("Invalid token format");
        }
    }

    // 토큰 만료 체크
    public boolean isTokenExpired(String token) {
        try {
            Date expiration = getClaimsFromToken(token).getExpiration();
            boolean expired = expiration.before(new Date());
            if (expired) {
                log.debug("Token is expired. Expiration time: {}", expiration);
            }
            return expired;
        } catch (ExpiredJwtException e) {
            log.debug("Token already expired: {}", e.getMessage());
            return true;
        } catch (Exception e) {
            log.error("Error checking token expiration: {}", e.getMessage());
            return true;
        }
    }

    // 토큰 만료 시간 조회
    public Date getExpirationFromToken(String token) {
        try {
            return getClaimsFromToken(token).getExpiration();
        } catch (Exception e) {
            log.error("Failed to get expiration from token: {}", e.getMessage());
            throw new JwtException("Invalid token format");
        }
    }

    // Bearer 접두사 제거
    public String extractToken(String bearerToken) {
        if (bearerToken != null && bearerToken.startsWith(TOKEN_TYPE)) {
            return bearerToken.substring(TOKEN_TYPE.length());
        }
        return bearerToken;
    }

    // Claims 추출 (내부 메서드)
    private Claims getClaimsFromToken(String token) {
        try {
            String cleanToken = extractToken(token);
            return Jwts.parserBuilder()
                    .setSigningKey(secretKey)
                    .build()
                    .parseClaimsJws(cleanToken)
                    .getBody();
        } catch (ExpiredJwtException e) {
            log.warn("Attempting to get claims from expired token");
            throw e;
        } catch (Exception e) {
            log.error("Failed to parse token claims: {}", e.getMessage());
            throw new JwtException("Invalid token format");
        }
    }

    // 토큰 정보 출력 (디버깅용)
    public void printTokenInfo(String token) {
        try {
            Claims claims = getClaimsFromToken(token);
            log.info("Token Info - Subject: {}, Issued: {}, Expires: {}",
                    claims.getSubject(),
                    claims.getIssuedAt(),
                    claims.getExpiration());
        } catch (Exception e) {
            log.error("Cannot print token info: {}", e.getMessage());
        }
    }

}
