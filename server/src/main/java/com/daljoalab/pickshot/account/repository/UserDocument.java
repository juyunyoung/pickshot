package com.daljoalab.pickshot.account.repository;

import java.time.Instant;
import java.util.List;

/** Firestore users/{uid} 문서. 필드 이름은 저장 시 snake_case로 바꾼다. */
public record UserDocument(
        String uid,
        String email,
        boolean emailVerified,
        boolean privateRelayEmail,
        String displayName,
        String givenName,
        String familyName,
        String nickname,
        String profileImagePath,
        String locale,
        List<String> providers,
        String captionTheme,
        String role,
        String status,
        Instant createdAt,
        Instant updatedAt
) {
}
