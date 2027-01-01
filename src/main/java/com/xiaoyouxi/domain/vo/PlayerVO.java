package com.xiaoyouxi.domain.vo;

public record PlayerVO(long id, String nickname, String color, long roomId,
                       int slot, boolean online, String pose, double x, double z,
                       Long targetId, ActivityVO activity) {
}
