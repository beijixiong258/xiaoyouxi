package com.xiaoyouxi.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ChatMessage {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long authorId;
    private String channel;
    private Long roomId;
    private Long targetId;
    private String text;
    private Long sentAt;
}
