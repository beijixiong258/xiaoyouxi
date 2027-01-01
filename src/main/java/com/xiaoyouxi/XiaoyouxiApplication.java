package com.xiaoyouxi;

import com.xiaoyouxi.config.CommunityProperties;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@MapperScan("com.xiaoyouxi.mapper")
@EnableConfigurationProperties(CommunityProperties.class)
public class XiaoyouxiApplication {
    public static void main(String[] args) {
        SpringApplication.run(XiaoyouxiApplication.class, args);
    }
}
