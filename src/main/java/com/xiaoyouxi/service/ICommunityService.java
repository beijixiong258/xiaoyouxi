package com.xiaoyouxi.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.xiaoyouxi.domain.dto.BuildingDTO;
import com.xiaoyouxi.domain.entity.Community;
import com.xiaoyouxi.domain.entity.DormRoom;

import java.util.List;

public interface ICommunityService extends IService<Community> {
    void initialize();
    void rename(BuildingDTO dto);
    List<DormRoom> rooms();
    String title();
}
