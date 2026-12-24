package com.daljoalab.pickshot.character.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 보낸 값만 바꾼다. 메모는 빈 문자열을 보내면 지워진다. */
public record UpdateCharacterRequest(
        String houseId,
        @Size(max = 30, message = "캐릭터 이름은 30자까지 쓸 수 있어요.")
        @Pattern(regexp = "(?s).*\\S.*", message = "캐릭터 이름을 적어 주세요.")
        String name,
        @Size(max = 500, message = "메모는 500자까지 쓸 수 있어요.")
        String memo,
        Boolean favorite,
        String coverUploadId
) {
}
