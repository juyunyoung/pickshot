package com.daljoalab.pickshot.upload.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

/** 사진 한 장 올리기 요청. 원본과 작은 사본(섬네일)을 같은 형식으로 함께 올린다. */
public record UploadRequest(
        @NotNull(message = "사진 형식을 알 수 없어요.")
        @Pattern(regexp = "^image/(jpeg|png|webp)$", message = "JPG·PNG·WEBP 사진만 올릴 수 있어요.")
        String contentType,
        @NotNull(message = "사진 크기를 알 수 없어요.")
        @Positive(message = "빈 파일은 올릴 수 없어요.")
        @Max(value = 20 * 1024 * 1024, message = "사진은 20MB까지 올릴 수 있어요.")
        Long size
) {
}
