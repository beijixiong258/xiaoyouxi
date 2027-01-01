package com.xiaoyouxi.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record BuildingDTO(
        @NotBlank @Size(max = 24) String name,
        @NotNull @Size(min = 3, max = 3) List<@NotBlank @Size(max = 12) String> rooms) {
}
