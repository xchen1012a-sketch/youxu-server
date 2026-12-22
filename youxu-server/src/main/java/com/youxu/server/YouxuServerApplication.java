package com.youxu.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 项目的启动类
 *



 */
@SuppressWarnings("SpringComponentScan") // 忽略 IDEA 无法识别 ${youxu.info.base-package}
@SpringBootApplication(scanBasePackages = {"${youxu.info.base-package}.server", "${youxu.info.base-package}.module"})
public class YouxuServerApplication {

    public static void main(String[] args) {




        SpringApplication.run(YouxuServerApplication.class, args);
//        new SpringApplicationBuilder(YouxuServerApplication.class)
//                .applicationStartup(new BufferingApplicationStartup(20480))
//                .run(args);




    }

}
