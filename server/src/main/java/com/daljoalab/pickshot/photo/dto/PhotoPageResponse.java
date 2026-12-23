package com.daljoalab.pickshot.photo.dto;

import java.util.List;

/** nextCursor 가 없으면 마지막 쪽 */
public record PhotoPageResponse(List<PhotoResponse> items, String nextCursor) {
}
