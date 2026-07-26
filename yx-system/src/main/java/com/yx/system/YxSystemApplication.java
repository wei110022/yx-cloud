package com.yx.system;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import com.yx.common.security.annotation.EnableCustomConfig;
import com.yx.common.security.annotation.EnableRyFeignClients;
import de.codecentric.boot.admin.server.config.EnableAdminServer;

/**
 * 系统模块
 * 
 * @author Yx
 */
@EnableCustomConfig
@EnableRyFeignClients
@EnableAdminServer
@SpringBootApplication(scanBasePackages = "com.yx")
public class YxSystemApplication
{
    public static void main(String[] args)
    {
        SpringApplication.run(YxSystemApplication.class, args);
        System.out.println("(♥◠‿◠)ﾉﾞ  系统模块启动成功   ლ(´ڡ`ლ)ﾞ  \n" +
                " .-------.       ____     __        \n" +
                " |  _ _   \\      \\   \\   /  /    \n" +
                " | ( ' )  |       \\  _. /  '       \n" +
                " |(_ o _) /        _( )_ .'         \n" +
                " | (_,_).' __  ___(_ o _)'          \n" +
                " |  |\\ \\  |  ||   |(_,_)'         \n" +
                " |  | \\ `'   /|   `-'  /           \n" +
                " |  |  \\    /  \\      /           \n" +
                " ''-'   `'-'    `-..-'              ");
    }
}
