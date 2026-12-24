package com.daljoalab.pickshot.auth;

import com.daljoalab.pickshot.global.config.PickshotProperties;
import com.daljoalab.pickshot.global.exception.ApiException;
import com.daljoalab.pickshot.global.firebase.AuthGateway;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class KakaoAuthServiceTest {

    KakaoClient kakao = mock(KakaoClient.class);
    AuthGateway auth = mock(AuthGateway.class);

    static PickshotProperties props(String env, Long appId) {
        return new PickshotProperties(env, "p", "b", "", "https://kapi.kakao.com", appId, List.of());
    }

    @Test
    void 우리_앱_토큰이면_커스텀_토큰_발급() {
        when(kakao.tokenInfo("t")).thenReturn(new KakaoClient.TokenInfo(42L, 7L));
        when(auth.createCustomToken("kakao:42", Map.of("provider", "kakao"))).thenReturn("custom");

        assertThat(new KakaoAuthService(kakao, auth, props("dev", 7L)).exchange("t")).isEqualTo("custom");
    }

    @Test
    void 다른_앱_토큰이면_거절() {
        when(kakao.tokenInfo("t")).thenReturn(new KakaoClient.TokenInfo(42L, 999L));

        assertThatThrownBy(() -> new KakaoAuthService(kakao, auth, props("dev", 7L)).exchange("t"))
                .isInstanceOf(ApiException.class);
        verifyNoInteractions(auth);
    }

    @Test
    void 앱_ID_설정이_없으면_local_외에는_거절() {
        when(kakao.tokenInfo("t")).thenReturn(new KakaoClient.TokenInfo(42L, 7L));

        assertThatThrownBy(() -> new KakaoAuthService(kakao, auth, props("prod", null)).exchange("t"))
                .isInstanceOf(ApiException.class);
        verifyNoInteractions(auth);
    }
}
