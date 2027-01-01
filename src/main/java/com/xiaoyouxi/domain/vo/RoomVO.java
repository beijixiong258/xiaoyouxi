package com.xiaoyouxi.domain.vo;

import com.xiaoyouxi.domain.entity.DormRoom;

public record RoomVO(long id, String name, int index, int capacity) {
    public static RoomVO from(DormRoom room) {
        return new RoomVO(room.getId(), room.getName(), room.getRoomIndex(),
                room.getLayoutKey().capacity());
    }
}
