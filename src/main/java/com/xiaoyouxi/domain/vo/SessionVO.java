package com.xiaoyouxi.domain.vo;

public record SessionVO(boolean authenticated, String csrf, String name, boolean mustChange) {
}
