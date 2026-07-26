package com.yx.document;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import com.yx.common.security.annotation.EnableCustomConfig;
import com.yx.common.security.annotation.EnableRyFeignClients;

/**
 * 云文档模块
 *
 * @author yx
 */
@EnableCustomConfig
@EnableRyFeignClients
@SpringBootApplication(scanBasePackages = "com.yx")
public class YxDocumentApplication
{
    public static void main(String[] args)
    {
        SpringApplication.run(YxDocumentApplication.class, args);
        System.out.println("(♥◠‿◠)ﾉﾞ  云文档模块启动成功   ლ(´ڡ`ლ)ﾞ");
    }
}
