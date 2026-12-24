package com.daljoalab.pickshot.global.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * application.yml 의 pickshot.* 설정.
 *
 * @param env               local | dev | prod
 * @param firebaseProjectId Firebase(GCP) 프로젝트 ID
 * @param userBucket        사용자 파일 버킷 (비공개)
 * @param storageSigner     서명 URL을 만들 서비스 계정 이메일. 내 컴퓨터에서 dev로 실행할 때만
 * @param kakaoApiBaseUrl   카카오 API 주소
 * @param kakaoAppId        카카오 앱 ID (토큰이 우리 앱 것인지 확인). local 외에는 필수
 * @param corsOrigins       허용 Origin (Capacitor 웹뷰·관리자 웹)
 */
@ConfigurationProperties(prefix = "pickshot")
public record PickshotProperties(
        String env,
        String firebaseProjectId,
        String userBucket,
        String storageSigner,
        String kakaoApiBaseUrl,
        Long kakaoAppId,
        java.util.List<String> corsOrigins
) {
    public boolean isLocal() {
        return "local".equals(env);
    }
}
