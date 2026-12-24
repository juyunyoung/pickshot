package com.daljoalab.pickshot.global.config;

import com.daljoalab.pickshot.global.security.ErrorResponseWriter;
import com.daljoalab.pickshot.global.security.FirebaseAuthenticationFilter;
import com.daljoalab.pickshot.global.security.TokenVerifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * 모든 API는 Firebase ID 토큰 필수.
 * 예외: /actuator/health, POST /auth/kakao, GET /app/config, (local·dev) API 문서, (local) 임시 파일 저장소
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, TokenVerifier tokenVerifier,
                                            PickshotProperties props) throws Exception {
        boolean docsOpen = !"prod".equals(props.env());
        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> {})
                .httpBasic(b -> b.disable())
                .formLogin(f -> f.disable())
                .logout(l -> l.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers("/actuator/health", "/actuator/health/**").permitAll();
                    auth.requestMatchers(HttpMethod.POST, "/auth/kakao").permitAll();
                    auth.requestMatchers(HttpMethod.GET, "/app/config").permitAll();
                    auth.requestMatchers("/error").permitAll();
                    if (props.isLocal()) {
                        auth.requestMatchers("/local-storage").permitAll();
                    }
                    if (docsOpen) {
                        auth.requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll();
                    }
                    auth.anyRequest().authenticated();
                })
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) ->
                                ErrorResponseWriter.write(res, 401, "unauthorized", "로그인이 필요해요."))
                        .accessDeniedHandler((req, res, ex) ->
                                ErrorResponseWriter.write(res, 403, "forbidden", "권한이 없어요.")))
                .addFilterBefore(new FirebaseAuthenticationFilter(tokenVerifier),
                        UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /** 앱 웹뷰(capacitor://localhost, https://localhost)·개발 서버·관리자 웹만 허용. 쿠키는 쓰지 않는다. */
    @Bean
    CorsConfigurationSource corsConfigurationSource(PickshotProperties props) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(props.corsOrigins() == null ? List.of() : props.corsOrigins());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setAllowCredentials(false);
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
