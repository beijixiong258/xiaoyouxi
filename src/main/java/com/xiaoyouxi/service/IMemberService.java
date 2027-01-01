package com.xiaoyouxi.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.xiaoyouxi.domain.dto.MemberDTO;
import com.xiaoyouxi.domain.dto.PasswordDTO;
import com.xiaoyouxi.domain.entity.Member;

public interface IMemberService extends IService<Member> {
    Member findByUsername(String username);
    void provision(Long id, MemberDTO dto);
    void changePassword(long id, PasswordDTO dto);
    void changeColor(long id, String color);
}
