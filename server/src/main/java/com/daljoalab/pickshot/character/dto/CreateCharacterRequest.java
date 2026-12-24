package com.daljoalab.pickshot.character.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCharacterRequest(
        @NotBlank(message = "어느 작품의 캐릭터인지 골라 주세요.")
        String houseId,
        @NotBlank(message = "캐릭터 이름을 적어 주세요.")
        @Size(max = 30, message = "캐릭터 이름은 30자까지 쓸 수 있어요.")
        String name,
        @Size(max = 500, message = "메모는 500자까지 쓸 수 있어요.")
        String memo,
        Boolean favorite,
        String coverUploadId
) {
}
