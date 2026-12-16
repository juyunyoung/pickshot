package com.daljoalab.pickshot.support;

import com.daljoalab.pickshot.global.security.FirebasePrincipal;
import com.daljoalab.pickshot.global.security.TokenVerifier;

import java.util.Map;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

public final class TestTokens {

    public static final String VALID = "valid-token";
    public static final FirebasePrincipal USER = new FirebasePrincipal(
            "uid-1", "a@example.com", true, "홍길동", "google.com", Map.of());

    private TestTokens() {
    }

    public static void stub(TokenVerifier verifier) throws Exception {
        when(verifier.verify(anyString()))
                .thenThrow(new TokenVerifier.InvalidTokenException("bad", false, null));
        when(verifier.verify(eq(VALID))).thenReturn(USER);
    }
}
