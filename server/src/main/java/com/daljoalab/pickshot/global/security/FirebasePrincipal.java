package com.daljoalab.pickshot.global.security;

import java.util.Map;

/**
 * 검증된 Firebase ID 토큰에서 꺼낸 로그인 사용자.
 *
 * @param provider firebase.sign_in_provider (google.com, apple.com, password, custom 등)
 */
public record FirebasePrincipal(
        String uid,
        String email,
        boolean emailVerified,
        String name,
        String provider,
        Map<String, Object> claims
) {
    public String role() {
        Object role = claims == null ? null : claims.get("role");
        return role instanceof String s ? s : "user";
    }
}
