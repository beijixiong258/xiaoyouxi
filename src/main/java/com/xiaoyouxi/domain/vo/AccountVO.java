package com.xiaoyouxi.domain.vo;

import com.xiaoyouxi.domain.entity.Member;

public record AccountVO(long id, String username, String nickname, long roomId,
                        int slot, boolean enabled, boolean admin) {
    public static AccountVO from(Member member) {
        return new AccountVO(member.getId(), member.getUsername(), member.getNickname(),
                member.getRoomId(), member.getSlot(), member.getEnabled(), member.getAdmin());
    }
}
