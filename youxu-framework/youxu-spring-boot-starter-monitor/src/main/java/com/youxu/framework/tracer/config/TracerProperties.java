package com.youxu.framework.tracer.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * BizTracer配置类
 */
@ConfigurationProperties("youxu.tracer")
@Data
public class TracerProperties {
}
