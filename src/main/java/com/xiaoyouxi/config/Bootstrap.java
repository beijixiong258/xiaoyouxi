package com.xiaoyouxi.config;

import com.xiaoyouxi.service.ICommunityService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class Bootstrap implements SmartInitializingSingleton {
    private final ICommunityService community;

    @Override
    public void afterSingletonsInstantiated() {
        community.initialize();
    }
}
