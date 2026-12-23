package com.daljoalab.pickshot.house.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 보낸 값만 바꾼다. 메모는 빈 문자열을 보내면 지워진다. */
public record UpdateHouseRequest(
        @Size(max = 50, message = "작품 제목은 50자까지 쓸 수 있어요.")
        @Pattern(regexp = "(?s).*\\S.*", message = "작품 제목을 적어 주세요.")
        String title,
        @Size(max = 500, message = "메모는 500자까지 쓸 수 있어요.")
        String memo,
        String coverUploadId
) {
}
