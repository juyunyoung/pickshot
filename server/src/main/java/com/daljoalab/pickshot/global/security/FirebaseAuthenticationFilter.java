package com.daljoalab.pickshot.global.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Authorization: Bearer <Firebase ID token> 을 검증해 인증 주체를 넣는다.
 * 헤더가 없으면 그냥 넘기고(공개 경로 허용), 잘못된 토큰이면 바로 401, 인증 서비스 장애면 503.
 */
public class FirebaseAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER = "Bearer ";

    private final TokenVerifier tokenVerifier;

    public FirebaseAuthenticationFilter(TokenVerifier tokenVerifier) {
        this.tokenVerifier = tokenVerifier;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith(BEARER)) {
            chain.doFilter(request, response);
            return;
        }
        String token = header.substring(BEARER.length()).trim();
        try {
            FirebasePrincipal principal = tokenVerifier.verify(token);
            var auth = new UsernamePasswordAuthenticationToken(principal, null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + principal.role().toUpperCase())));
            SecurityContextHolder.getContext().setAuthentication(auth);
            chain.doFilter(request, response);
        } catch (TokenVerifier.InvalidTokenException e) {
            SecurityContextHolder.clearContext();
            if (e.isServiceUnavailable()) {
                ErrorResponseWriter.write(response, 503, "auth_unavailable", "로그인 확인이 잠시 안 돼요. 잠시 후 다시 시도해 주세요.");
            } else {
                ErrorResponseWriter.write(response, 401, "invalid_token", "로그인이 만료됐어요. 다시 로그인해 주세요.");
            }
        }
    }
}
