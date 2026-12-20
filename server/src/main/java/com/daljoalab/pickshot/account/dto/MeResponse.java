package com.daljoalab.pickshot.account.dto;

import com.daljoalab.pickshot.account.repository.UserDocument;

import java.util.List;

/** 내 정보. profileCompleted=false 면 앱이 프로필 만들기 화면으로 보낸다. */
public record MeResponse(
        String uid,
        String email,
        boolean emailVerified,
        String nickname,
        String displayName,
        String locale,
        String captionTheme,
        List<String> providers,
        boolean profileCompleted
) {
    public static MeResponse from(UserDocument u) {
        return new MeResponse(u.uid(), u.email(), u.emailVerified(), u.nickname(), u.displayName(),
                u.locale(), u.captionTheme(), u.providers(), u.nickname() != null && !u.nickname().isBlank());
    }
}
