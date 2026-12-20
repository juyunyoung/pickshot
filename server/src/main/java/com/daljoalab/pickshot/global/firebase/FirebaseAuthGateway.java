package com.daljoalab.pickshot.global.firebase;

import com.daljoalab.pickshot.global.exception.ApiException;
import com.google.firebase.auth.AuthErrorCode;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class FirebaseAuthGateway implements AuthGateway {

    private final FirebaseAuth firebaseAuth;

    public FirebaseAuthGateway(FirebaseAuth firebaseAuth) {
        this.firebaseAuth = firebaseAuth;
    }

    @Override
    public String createCustomToken(String uid, Map<String, Object> claims) {
        try {
            return firebaseAuth.createCustomToken(uid, claims);
        } catch (FirebaseAuthException e) {
            throw ApiException.unavailable("로그인 처리가 잠시 안 돼요. 잠시 후 다시 시도해 주세요.");
        }
    }

    @Override
    public void deleteUser(String uid) {
        try {
            firebaseAuth.deleteUser(uid);
        } catch (FirebaseAuthException e) {
            if (e.getAuthErrorCode() == AuthErrorCode.USER_NOT_FOUND) {
                return;
            }
            throw ApiException.unavailable("탈퇴 처리가 잠시 안 돼요. 잠시 후 다시 시도해 주세요.");
        }
    }
}
