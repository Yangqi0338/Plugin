package com.newzkl.platform.plugin.blockchain.infrastructure.config;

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
     * 存证失败重试上限(上链失败超限置 FAIL, 后置处理失败超限置 POST_FAIL)
     */
    public static int maxRetry = 5;

    /**
     * 定时任务单批扫描量
     */
    public static int batchSize = 100;

    /**
     * 设置存证失败重试上限
     *
     * @param maxRetry 重试上限
     */
    public void setMaxRetry(int maxRetry) {
        BlockchainEvidenceProperties.maxRetry = maxRetry;
    }

    /**
     * 设置定时任务单批扫描量
     *
     * @param batchSize 单批扫描量
     */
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

        /**
         * 设置存证介质标识
         *
         * @param provider 介质标识
         */
        public void setProvider(String provider) {
            Chain.provider = provider;
        }

        /**
         * 设置链平台基础地址
         *
         * @param baseUrl 基础地址
         */
        public void setBaseUrl(String baseUrl) {
            Chain.baseUrl = baseUrl;
        }

        /**
         * 设置平台应用 ID
         *
         * @param appId 应用 ID
         */
        public void setAppId(String appId) {
            Chain.appId = appId;
        }

        /**
         * 设置平台密钥
         *
         * @param appSecret 密钥
         */
        public void setAppSecret(String appSecret) {
            Chain.appSecret = appSecret;
        }
    }
}
