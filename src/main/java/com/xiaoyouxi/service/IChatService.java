package com.xiaoyouxi.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.xiaoyouxi.domain.dto.ActionDTO;
import com.xiaoyouxi.domain.entity.ChatMessage;
import com.xiaoyouxi.domain.entity.Member;
import com.xiaoyouxi.domain.vo.MessageVO;

import java.util.List;
import java.util.Map;

public interface IChatService extends IService<ChatMessage> {
    void post(Member me, ActionDTO action, Map<Long, Member> roster);
    List<MessageVO> visibleTo(Member me, Map<Long, Member> roster);
}
