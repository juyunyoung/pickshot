package com.daljoalab.pickshot.photo.repository;

/** 사진 출처와 앨범에 넣을 때 오르는 호감도 (PRD 5.2) */
public enum PhotoSource {
    UPLOAD("upload", 1),
    FRAME_SHOT("frame_shot", 3),
    COMPOSITE("composite", 2);

    private final String key;
    private final int points;

    PhotoSource(String key, int points) {
        this.key = key;
        this.points = points;
    }

    public String key() {
        return key;
    }

    public int points() {
        return points;
    }

    public static PhotoSource of(String key) {
        for (PhotoSource s : values()) {
            if (s.key.equals(key)) {
                return s;
            }
        }
        throw new IllegalArgumentException("알 수 없는 사진 출처: " + key);
    }
}
