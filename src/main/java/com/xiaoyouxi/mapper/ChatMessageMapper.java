package com.xiaoyouxi.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiaoyouxi.domain.entity.ChatMessage;
import org.apache.ibatis.annotations.Select;

public interface ChatMessageMapper extends BaseMapper<ChatMessage> {
    @Select("SELECT COALESCE(MAX(id), 0) FROM chat_message")
    long latestId();
}
