package com.yx.im;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 即时通讯IM模块
 *
 * @author Yx
 */
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.yx.im.feign")
@SpringBootApplication
@MapperScan("com.yx.im.mapper")
public class YxImApplication
{
    public static void main(String[] args)
    {
        SpringApplication.run(YxImApplication.class, args);
        System.out.println("(♥◠‿◠)ﾉﾞ  即时通讯IM模块启动成功   ლ(´ڡ`ლ)ﾞ");
    }
}
