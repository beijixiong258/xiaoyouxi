package com.xiaoyouxi.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PasswordDTO(
        @NotBlank @Size(max = 64) String oldPassword,
        @NotBlank @Size(min = 8, max = 64) String password) {
}
