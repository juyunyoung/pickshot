package com.daljoalab.pickshot.photo.repository;

import com.daljoalab.pickshot.global.exception.ApiException;

import java.time.Instant;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 앨범 다음 쪽 위치. 가리키던 사진이 지워져도 이어서 볼 수 있게 시각과 ID를 담는다. */
public record PhotoCursor(Instant createdAt, String photoId) {

    private static final Pattern FORMAT = Pattern.compile("^(\\d{1,11})\\.(\\d{1,9})_([0-9a-f]{32})$");

    public static PhotoCursor of(PhotoDocument p) {
        return new PhotoCursor(p.createdAt(), p.id());
    }

    public static PhotoCursor parse(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        Matcher m = FORMAT.matcher(value);
        if (!m.matches()) {
            throw ApiException.badRequest("invalid_cursor", "목록을 처음부터 다시 불러와 주세요.");
        }
        return new PhotoCursor(Instant.ofEpochSecond(Long.parseLong(m.group(1)), Long.parseLong(m.group(2))), m.group(3));
    }

    public String encode() {
        return createdAt.getEpochSecond() + "." + createdAt.getNano() + "_" + photoId;
    }
}
