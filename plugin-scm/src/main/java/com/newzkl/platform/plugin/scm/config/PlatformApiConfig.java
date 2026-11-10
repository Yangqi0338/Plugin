package com.newzkl.platform.plugin.scm.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Platform API 配置
 *
 * @author KC
 */
@Data
@Component
@ConfigurationProperties(prefix = "platform.api")
public class PlatformApiConfig {

    /**
     * Platform API 基础地址
     */
    private String baseUrl = "http://platform-api.newzkl.com";

    /**
     * 应用 ID
     */
    private String appId;

    /**
     * 应用密钥
     */
    private String appSecret;

    /**
     * Platform 渠道类型（固定值，用于填充渠道快照 channelType）
     */
    private String channelType = "PLATFORM";
}
