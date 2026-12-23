package com.daljoalab.pickshot.house.dto;

import java.time.Instant;

/** 친구 집(최애 작품). coverUrl 은 잠깐만 쓸 수 있는 서명 URL */
public record HouseResponse(
        String id,
        String title,
        String memo,
        String coverUrl,
        int characterCount,
        Instant createdAt
) {
}
