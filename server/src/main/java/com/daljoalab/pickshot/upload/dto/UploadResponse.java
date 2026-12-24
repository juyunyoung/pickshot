package com.daljoalab.pickshot.upload.dto;

import java.util.Map;

/** uploadId 는 집·친구·앨범 저장 API에 넘긴다. image·thumb 에는 각각 headers 를 붙여 PUT 한다. */
public record UploadResponse(String uploadId, Target image, Target thumb) {

    public record Target(String url, Map<String, String> headers) {
    }
}
