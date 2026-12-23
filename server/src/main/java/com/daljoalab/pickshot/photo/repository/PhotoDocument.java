package com.daljoalab.pickshot.photo.repository;

import java.time.Instant;

/** Firestore photos/{photoId} 문서 (캐릭터 앨범 사진). source 는 {@link PhotoSource#key()} */
public record PhotoDocument(
        String id,
        String ownerUid,
        String characterId,
        PhotoSource source,
        String imagePath,
        String thumbPath,
        int width,
        int height,
        Instant createdAt
) {
}
