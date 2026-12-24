package com.daljoalab.pickshot.photo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

/** 올린 사진을 앨범에 넣기. 출처는 서버가 정한다 (지금은 업로드만). */
public record AddPhotoRequest(
        @NotBlank(message = "사진을 골라 주세요.")
        String uploadId,
        @Positive(message = "사진 크기 값이 올바르지 않아요.") @Max(value = 20000, message = "사진이 너무 커요.")
        int width,
        @Positive(message = "사진 크기 값이 올바르지 않아요.") @Max(value = 20000, message = "사진이 너무 커요.")
        int height
) {
}
