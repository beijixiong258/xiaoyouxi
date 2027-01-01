package com.xiaoyouxi.domain.vo;

import java.util.List;

public record WorldVO(String name, long me, boolean admin, List<RoomVO> rooms,
                      List<PlayerVO> players, List<MessageVO> messages,
                      boolean night, boolean rain, boolean cats, String notice, String digest,
                      long serverTime) {
}
