package com.daljoalab.pickshot.auth;

import com.daljoalab.pickshot.global.config.PickshotProperties;
import com.daljoalab.pickshot.global.exception.ApiException;
import com.daljoalab.pickshot.global.firebase.AuthGateway;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * 카카오 access token → Firebase 커스텀 토큰 (UID: kakao:{카카오 회원번호}).
 * 다른 앱에서 받은 카카오 토큰으로 로그인하지 못하도록 app_id 를 확인한다.
 */
@Service
public class KakaoAuthService {

    private final KakaoClient kakaoClient;
    private final AuthGateway authGateway;
    private final PickshotProperties props;

    public KakaoAuthService(KakaoClient kakaoClient, AuthGateway authGateway, PickshotProperties props) {
        this.kakaoClient = kakaoClient;
        this.authGateway = authGateway;
        this.props = props;
    }

    public String exchange(String kakaoAccessToken) {
        KakaoClient.TokenInfo info = kakaoClient.tokenInfo(kakaoAccessToken);
        Long expectedAppId = props.kakaoAppId();
        if (expectedAppId == null && !props.isLocal()) {
            throw ApiException.unavailable("카카오 로그인이 아직 준비되지 않았어요.");
        }
        if (expectedAppId != null && !expectedAppId.equals(info.app_id())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "invalid_kakao_token", "카카오 로그인을 다시 해 주세요.");
        }
        return authGateway.createCustomToken("kakao:" + info.id(), Map.of("provider", "kakao"));
    }
}
