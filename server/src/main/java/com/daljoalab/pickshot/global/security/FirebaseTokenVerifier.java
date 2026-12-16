package com.daljoalab.pickshot.global.security;

import com.google.firebase.ErrorCode;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class FirebaseTokenVerifier implements TokenVerifier {

    private final FirebaseAuth firebaseAuth;

    public FirebaseTokenVerifier(FirebaseAuth firebaseAuth) {
        this.firebaseAuth = firebaseAuth;
    }

    @Override
    public FirebasePrincipal verify(String idToken) throws InvalidTokenException {
        try {
            // 탈퇴·비활성 계정 토큰도 막도록 폐기 여부까지 확인
            FirebaseToken token = firebaseAuth.verifyIdToken(idToken, true);
            return new FirebasePrincipal(
                    token.getUid(),
                    token.getEmail(),
                    token.isEmailVerified(),
                    token.getName(),
                    signInProvider(token.getClaims()),
                    token.getClaims());
        } catch (FirebaseAuthException e) {
            boolean unavailable = e.getAuthErrorCode() == null && e.getErrorCode() == ErrorCode.UNAVAILABLE;
            throw new InvalidTokenException("invalid token", unavailable, e);
        } catch (IllegalArgumentException e) {
            throw new InvalidTokenException("malformed token", false, e);
        }
    }

    @SuppressWarnings("unchecked")
    private static String signInProvider(Map<String, Object> claims) {
        Object firebase = claims.get("firebase");
        if (firebase instanceof Map<?, ?> map && map.get("sign_in_provider") instanceof String p) {
            return p;
        }
        return null;
    }
}
