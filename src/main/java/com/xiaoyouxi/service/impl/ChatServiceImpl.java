package com.xiaoyouxi.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.xiaoyouxi.common.GameException;
import com.xiaoyouxi.domain.dto.ActionDTO;
import com.xiaoyouxi.domain.entity.ChatMessage;
import com.xiaoyouxi.domain.entity.Member;
import com.xiaoyouxi.domain.vo.MessageVO;
import com.xiaoyouxi.mapper.ChatMessageMapper;
import com.xiaoyouxi.service.IChatService;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

@Service
public class ChatServiceImpl extends ServiceImpl<ChatMessageMapper, ChatMessage> implements IChatService {
    @Override
    public void post(Member me, ActionDTO action, Map<Long, Member> roster) {
        if (action.text() == null || action.text().isBlank() || action.channel() == null) {
            throw new GameException("消息不能为空");
        }
        ChatMessage message = new ChatMessage();
        message.setAuthorId(me.getId());
        message.setText(action.text().strip());
        message.setChannel(action.channel());
        message.setSentAt(System.currentTimeMillis());
        switch (action.channel()) {
            case "ALL" -> { }
            case "ROOM" -> message.setRoomId(me.getRoomId());
            case "NOTE" -> {
                Member recipient = roster.get(action.targetId());
                if (recipient == null || !recipient.getEnabled() || recipient.getId().equals(me.getId())) {
                    throw new GameException("请选择一位可以收便签的朋友");
                }
                message.setTargetId(recipient.getId());
            }
            default -> throw new GameException("频道不存在");
        }
        save(message);
    }

    @Override
    public List<MessageVO> visibleTo(Member me, Map<Long, Member> roster) {
        // 分频道取历史，避免全楼聊天刷掉朋友留的便签。管理员也无权查看别人的便签。
        var all = lambdaQuery().eq(ChatMessage::getChannel, "ALL")
                .orderByDesc(ChatMessage::getId).last("LIMIT 35").list();
        var room = lambdaQuery().eq(ChatMessage::getChannel, "ROOM")
                .eq(ChatMessage::getRoomId, me.getRoomId())
                .gt(ChatMessage::getId, me.getRoomMessageFloor())
                .orderByDesc(ChatMessage::getId).last("LIMIT 35").list();
        var notes = lambdaQuery().eq(ChatMessage::getChannel, "NOTE")
                .and(q -> q.eq(ChatMessage::getAuthorId, me.getId())
                        .or().eq(ChatMessage::getTargetId, me.getId()))
                .orderByDesc(ChatMessage::getId).last("LIMIT 50").list();
        return Stream.of(all, room, notes).flatMap(List::stream)
                .sorted(Comparator.comparingLong(ChatMessage::getId))
                .map(m -> new MessageVO(m.getId(), m.getAuthorId(), roster.get(m.getAuthorId()).getNickname(),
                        m.getText(), m.getChannel(), m.getTargetId(), m.getSentAt())).toList();
    }
}
