package com.daljoalab.pickshot.photo.dto;

import java.time.Instant;

/** 앨범 사진. 목록에서는 thumbUrl 만, 한 장 조회에서는 imageUrl 도 준다. */
public record PhotoResponse(
        String id,
        String characterId,
        String source,
        String thumbUrl,
        String imageUrl,
        int width,
        int height,
        Instant createdAt
) {
}
