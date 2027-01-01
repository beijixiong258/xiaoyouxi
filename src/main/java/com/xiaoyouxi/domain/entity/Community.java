package com.xiaoyouxi.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Community {
    @TableId(type = IdType.INPUT)
    private Long id;
    private String name;
}
