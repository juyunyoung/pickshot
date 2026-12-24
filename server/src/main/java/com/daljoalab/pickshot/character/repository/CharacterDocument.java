package com.daljoalab.pickshot.character.repository;

import java.time.Instant;

/** Firestore characters/{characterId} 문서 (친구). affinity·photoCount 는 앨범 저장 트랜잭션만 바꾼다. */
public record CharacterDocument(
        String id,
        String ownerUid,
        String houseId,
        String name,
        String memo,
        String coverImagePath,
        String coverThumbPath,
        boolean favorite,
        long affinity,
        long photoCount,
        Instant createdAt,
        Instant updatedAt
) {
}
