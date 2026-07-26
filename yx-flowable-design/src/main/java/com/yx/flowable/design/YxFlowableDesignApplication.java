package com.yx.flowable.design;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * 流程设计器模块（Flowable 6.8 Modeler）
 *
 * @author Yx
 */
@EnableDiscoveryClient
@SpringBootApplication
@MapperScan("com.yx.flowable.design.mapper")
public class YxFlowableDesignApplication
{
    public static void main(String[] args)
    {
        SpringApplication.run(YxFlowableDesignApplication.class, args);
        System.out.println("(♥◠‿◠)ﾉﾞ  流程设计器模块启动成功   ლ(´ڡ`ლ)ﾞ");
    }
}
