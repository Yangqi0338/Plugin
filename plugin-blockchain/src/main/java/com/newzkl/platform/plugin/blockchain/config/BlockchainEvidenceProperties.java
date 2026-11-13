package com.newzkl.platform.plugin.blockchain.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 上链存证配置
 *
 * <p>节点接入已策略化(每个业务节点一个 {@code EvidenceNodeHandler} 实现类),
 * 本配置只承载重试阈值/扫描量与链介质参数</p>
 *
 * @author noah
 */
@Configuration
@ConfigurationProperties(prefix = "blockchain.evidence")
public class BlockchainEvidenceProperties {

    /**
     * 存证处理失败重试上限(超限置 FAIL 终态并返还次数, 未超限留 CHAINING 下轮重试)
     */
    public static int maxRetry = 3;

    /**
     * 定时任务单批扫描量
     */
    public static int batchSize = 100;

    public void setMaxRetry(int maxRetry) {
        BlockchainEvidenceProperties.maxRetry = maxRetry;
    }

    public void setBatchSize(int batchSize) {
        BlockchainEvidenceProperties.batchSize = batchSize;
    }

    /**
     * 链上存证介质配置
     *
     * @ext provider 控制条件装配: mysql=伪存证(默认) / ckc=中国知链; 换链只改此配置, 业务代码零改动
     */
    public static class Chain {

        /**
         * 存证介质标识 (mysql/ckc)
         */
        public static String provider = "mysql";

        /**
         * 链平台基础地址 (如 https://chain.haisejue.cn)
         */
        public static String baseUrl;

        /**
         * 平台分配的应用 ID (无默认值)
         */
        public static String appId;

        /**
         * 平台分配的密钥 (无默认值, 不落日志)
         */
        public static String appSecret;

        public void setProvider(String provider) {
            Chain.provider = provider;
        }

        public void setBaseUrl(String baseUrl) {
            Chain.baseUrl = baseUrl;
        }

        public void setAppId(String appId) {
            Chain.appId = appId;
        }

        public void setAppSecret(String appSecret) {
            Chain.appSecret = appSecret;
        }
    }
}
