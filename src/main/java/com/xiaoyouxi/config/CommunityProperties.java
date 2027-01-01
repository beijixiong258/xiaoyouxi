package com.xiaoyouxi.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@ConfigurationProperties("game")
@Validated
public record CommunityProperties(
        @NotBlank @Size(max = 24) String name,
        @Size(min = 3, max = 3) List<@NotBlank @Size(max = 12) String> rooms,
        @Pattern(regexp = "[a-zA-Z0-9_.-]{2,24}") String adminUsername,
        @NotBlank @Size(max = 16) String adminNickname) {
}
