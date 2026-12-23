package com.daljoalab.pickshot.character.dto;

import java.time.Instant;

/** 친구(캐릭터). rank 는 내 친구 전체에서의 호감도 순위 (같은 점수면 같은 순위) */
public record CharacterResponse(
        String id,
        String houseId,
        String name,
        String memo,
        String coverUrl,
        boolean favorite,
        long affinity,
        long photoCount,
        int rank,
        Instant createdAt
) {
}
