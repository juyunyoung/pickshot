package com.daljoalab.pickshot.account.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 로그인 직후·프로필 수정 때 보내는 값. 비어 있는 값은 기존 값을 유지한다.
 * displayName·givenName·familyName 은 SNS 기본정보(애플은 첫 로그인 때만 이름을 준다).
 */
public record UpsertMeRequest(
        @Size(min = 1, max = 20, message = "닉네임은 1~20자로 적어 주세요.")
        @Pattern(regexp = ".*\\S.*", message = "닉네임을 적어 주세요.")
        String nickname,
        @Size(max = 100) String displayName,
        @Size(max = 50) String givenName,
        @Size(max = 50) String familyName,
        @Pattern(regexp = "^[a-zA-Z]{2,3}([-_][a-zA-Z0-9]{2,4})?$", message = "언어 값이 올바르지 않아요.")
        String locale,
        @Pattern(regexp = "^(europe|gag|oriental|plain|manga)$", message = "테마 값이 올바르지 않아요.")
        String captionTheme
) {
}
