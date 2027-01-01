package com.xiaoyouxi.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Member {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    private String passwordHash;
    private String nickname;
    private Long roomId;
    private Integer slot;
    private String color;
    private Boolean admin;
    private Boolean enabled;
    private Boolean mustChange;
    private Integer authVersion;
    private Long roomMessageFloor;
}
