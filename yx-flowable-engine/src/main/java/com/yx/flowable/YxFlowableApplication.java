package com.yx.flowable;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 工作流引擎模块（Flowable 7.1.0，Spring Boot 3.4.1）
 *
 * @author Yx
 */
@EnableDiscoveryClient
@SpringBootApplication
@EnableFeignClients(basePackages = "com.yx.flowable.feign")
@MapperScan("com.yx.flowable.mapper")
public class YxFlowableApplication
{
    public static void main(String[] args)
    {
        SpringApplication.run(YxFlowableApplication.class, args);
        System.out.println("(♥◠‿◠)ﾉﾞ  工作流引擎模块启动成功   ლ(´ڡ`ლ)ﾞ");
    }
}
