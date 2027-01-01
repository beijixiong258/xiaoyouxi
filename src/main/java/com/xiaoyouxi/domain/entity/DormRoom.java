package com.xiaoyouxi.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.xiaoyouxi.game.RoomLayout;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DormRoom {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private RoomLayout layoutKey;
    private Integer roomIndex;
}
