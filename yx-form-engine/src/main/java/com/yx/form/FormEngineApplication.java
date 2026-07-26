package com.yx.form;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * 表单引擎模块（Spring Boot 4.0.3）
 *
 * @author Yx
 */
@EnableDiscoveryClient
@EnableFeignClients
@EnableAsync
@SpringBootApplication
public class FormEngineApplication
{
    public static void main(String[] args)
    {
        SpringApplication.run(FormEngineApplication.class, args);
        System.out.println("(♥◠‿◠)ﾉﾞ  表单引擎模块启动成功   ლ(´ڡ`ლ)ﾞ");
    }
}
