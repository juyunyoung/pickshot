package com.daljoalab.pickshot.house.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateHouseRequest(
        @NotBlank(message = "작품 제목을 적어 주세요.")
        @Size(max = 50, message = "작품 제목은 50자까지 쓸 수 있어요.")
        String title,
        @Size(max = 500, message = "메모는 500자까지 쓸 수 있어요.")
        String memo,
        String coverUploadId
) {
}
