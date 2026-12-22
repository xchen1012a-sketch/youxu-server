package com.youxu.module.infra.framework.file.config;

import com.youxu.module.infra.framework.file.core.client.FileClientFactory;
import com.youxu.module.infra.framework.file.core.client.FileClientFactoryImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 文件配置类
 */
@Configuration(proxyBeanMethods = false)
public class YouxuFileAutoConfiguration {

    @Bean
    public FileClientFactory fileClientFactory() {
        return new FileClientFactoryImpl();
    }

}
