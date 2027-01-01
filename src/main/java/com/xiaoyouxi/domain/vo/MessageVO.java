package com.xiaoyouxi.domain.vo;

public record MessageVO(long id, long authorId, String author, String text,
                        String channel, Long targetId, long at) {
}
