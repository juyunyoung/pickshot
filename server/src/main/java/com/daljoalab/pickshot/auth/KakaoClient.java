package com.daljoalab.pickshot.auth;

import com.daljoalab.pickshot.global.config.PickshotProperties;
import com.daljoalab.pickshot.global.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;

/** 카카오 access token 확인 (GET /v1/user/access_token_info). */
@Component
public class KakaoClient {

    public record TokenInfo(Long id, Long app_id) {
    }

    private final RestClient restClient;

    public KakaoClient(PickshotProperties props) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = RestClient.builder()
                .baseUrl(props.kakaoApiBaseUrl())
                .requestFactory(factory)
                .build();
    }

    public TokenInfo tokenInfo(String accessToken) {
        try {
            TokenInfo info = restClient.get()
                    .uri("/v1/user/access_token_info")
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .body(TokenInfo.class);
            if (info == null || info.id() == null) {
                throw invalid();
            }
            return info;
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().is4xxClientError()) {
                throw invalid();
            }
            throw ApiException.unavailable("카카오 로그인이 잠시 안 돼요. 잠시 후 다시 시도해 주세요.");
        } catch (RestClientException e) {
            throw ApiException.unavailable("카카오 로그인이 잠시 안 돼요. 잠시 후 다시 시도해 주세요.");
        }
    }

    private static ApiException invalid() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "invalid_kakao_token", "카카오 로그인을 다시 해 주세요.");
    }
}
