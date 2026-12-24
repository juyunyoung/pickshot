package com.daljoalab.pickshot.house.repository;

import java.time.Instant;

/** Firestore houses/{houseId} 문서 (최애 작품) */
public record HouseDocument(
        String id,
        String ownerUid,
        String title,
        String memo,
        String coverImagePath,
        String coverThumbPath,
        Instant createdAt,
        Instant updatedAt
) {
}
