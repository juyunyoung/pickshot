package com.daljoalab.pickshot.upload.service;

import java.util.Arrays;
import java.util.List;

/** 확정된 사진 한 장의 저장 경로 (원본·섬네일) */
public record ImagePaths(String image, String thumb) {

    public List<String> all() {
        return Arrays.asList(image, thumb);
    }
}
