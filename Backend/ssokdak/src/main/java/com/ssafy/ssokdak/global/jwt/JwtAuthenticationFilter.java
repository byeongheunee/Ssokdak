package com.ssafy.ssokdak.global.jwt;

import com.ssafy.ssokdak.global.exception.CustomException;
import com.ssafy.ssokdak.global.exception.ErrorCode;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final StringRedisTemplate redisTemplate;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String bearer = request.getHeader("Authorization");

        String uri = request.getRequestURI();
        boolean isOpenDeviceApi =
                (request.getMethod().equals("GET")  && uri.equals("/api/device/descriptions")) ||
                        (request.getMethod().equals("POST") && uri.equals("/api/device/records")) ||
                        (request.getMethod().equals("POST") && uri.equals("/api/device/conversation"));

        if (isOpenDeviceApi) {
            filterChain.doFilter(request, response);
            return;
        }

        if (StringUtils.hasText(bearer) && bearer.startsWith("Bearer ")) {
            String token = jwtUtil.extractToken(bearer);

            // 블랙리스트 체크
            if (Boolean.TRUE.equals(redisTemplate.hasKey("BL_TOKEN:" + token))) {
                throw new CustomException(ErrorCode.TOKEN_BLACKLISTED);
            }

            // 유효성 검사
            if (jwtUtil.validateToken(token)) {
                String email = jwtUtil.getEmailFromToken(token);

                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(email, null, null);
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        }
        filterChain.doFilter(request, response);
    }
}
