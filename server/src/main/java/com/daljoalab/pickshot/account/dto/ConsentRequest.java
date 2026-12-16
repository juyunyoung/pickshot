package com.daljoalab.pickshot.account.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ConsentRequest(
        @NotEmpty(message = "동의 항목이 비어 있어요.")
        @Size(max = 10)
        List<@Valid Item> items
) {
    /** type: terms(이용약관) · privacy(개인정보) · age14(만 14세 이상) · marketing(선택) */
    public record Item(
            @NotNull @Pattern(regexp = "^(terms|privacy|age14|marketing)$", message = "동의 항목이 올바르지 않아요.")
            String type,
            @NotBlank @Size(max = 20) String version,
            boolean granted
    ) {
    }
}
