package com.xiaoyouxi.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.annotation.JsonDeserialize;
import tools.jackson.databind.util.StdConverter;

public record ActionDTO(
        @NotBlank @Size(max = 16) String type,
        Double x, Double z, Long targetId,
        @Size(max = 160) String text,
        @Size(max = 8) String channel,
        @Size(max = 7) String color,
        @Size(max = 7) String kind,
        @JsonDeserialize(converter = ActionDTO.WholeMinutes.class) Integer minutes) {

    /** 保持整数语义，避免反序列化时把 1.5 分钟悄悄截断成 1 分钟。 */
    public static final class WholeMinutes extends StdConverter<Object, Integer> {
        @Override
        public Integer convert(Object value) {
            return value instanceof Integer minutes ? minutes : null;
        }
    }
}
