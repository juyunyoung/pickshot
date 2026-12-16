package com.daljoalab.pickshot.account.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DeviceRequest(
        @NotBlank @Pattern(regexp = "^(ios|android)$", message = "플랫폼 값이 올바르지 않아요.") String platform,
        @NotBlank @Size(max = 4096) String fcmToken,
        @Size(max = 32) String appVersion
) {
}
