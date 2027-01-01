package com.xiaoyouxi.domain.dto;

import jakarta.validation.constraints.*;

public record MemberDTO(
        @NotBlank @Pattern(regexp = "[a-zA-Z0-9_.-]{2,24}") String username,
        @NotBlank @Size(max = 16) String nickname,
        @Size(max = 64) String password,
        @NotNull @Positive Long roomId,
        @Min(1) int slot,
        @NotNull Boolean enabled) {
}
