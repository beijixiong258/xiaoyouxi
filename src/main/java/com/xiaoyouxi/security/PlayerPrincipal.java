package com.xiaoyouxi.security;

import com.xiaoyouxi.domain.entity.Member;
import lombok.Getter;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

@Getter
public class PlayerPrincipal extends User {
    private final long playerId;
    private final int authVersion;
    private final boolean mustChange;

    public PlayerPrincipal(Member member) {
        super(member.getUsername(), member.getPasswordHash(), member.getEnabled(), true, true, true,
                AuthorityUtils.createAuthorityList(member.getMustChange() ? "ROLE_NEW" :
                        (member.getAdmin() ? "ROLE_ADMIN" : "ROLE_PLAYER")));
        playerId = member.getId();
        authVersion = member.getAuthVersion();
        mustChange = member.getMustChange();
    }

    public boolean validFor(Member member) {
        return member != null && member.getEnabled() && member.getAuthVersion() == authVersion;
    }
}
