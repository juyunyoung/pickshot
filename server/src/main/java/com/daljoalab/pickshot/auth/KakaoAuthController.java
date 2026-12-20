package com.daljoalab.pickshot.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class KakaoAuthController {

    public record KakaoLoginRequest(@NotBlank @Size(max = 2048) String accessToken) {
    }

    public record CustomTokenResponse(String customToken) {
    }

    private final KakaoAuthService kakaoAuthService;

    public KakaoAuthController(KakaoAuthService kakaoAuthService) {
        this.kakaoAuthService = kakaoAuthService;
    }

    /** 공개 경로. 앱은 받은 customToken 으로 signInWithCustomToken 한다. */
    @PostMapping("/auth/kakao")
    public CustomTokenResponse kakao(@Valid @RequestBody KakaoLoginRequest req) {
        return new CustomTokenResponse(kakaoAuthService.exchange(req.accessToken()));
    }
}
