package com.xiaoyouxi.domain.vo;

/** 仅在自己的工位生效。结束时间为服务器计算的 Unix 毫秒时间戳。 */
public record ActivityVO(String kind, String text, long endsAt) {
}
