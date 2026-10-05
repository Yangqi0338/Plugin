package com.newzkl.platform.plugin.blockchain.infrastructure.client.ckc;

import com.dtflys.forest.http.ForestRequest;
import com.dtflys.forest.interceptor.Interceptor;
import com.newzkl.platform.plugin.blockchain.infrastructure.config.BlockchainEvidenceProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import cn.hutool.core.util.RandomUtil;

/**
 * CKC 请求签名拦截器
 *
 * <p>对照 {@code HuiFuInterceptor} 风格: 请求发送前统一注入公共参数
 * (appid/timestamp/nonce) 并按平台规则计算 sign 追加, 业务参数由 Forest
 * {@code @DataObject} 直接展开为表单字段, 本拦截器只补公共部分;
 * 换链时本类与 {@link CkcChainApi} 整体平替, 业务代码零感知</p>
 *
 * @author noah
 */
@Slf4j
@Component
public class CkcSignInterceptor implements Interceptor<Void> {

    /**
     * 请求发送前注入公共参数与签名
     *
     * <p>首个方法参数约定为业务参数 Map(key 为平台 API 字段名); 空值业务参数
     * 不参与签名亦不随请求发送(平台规则)</p>
     */
    @Override
    public boolean beforeExecute(ForestRequest request) {
        Map<String, String> bizParams = extractBizParams(request);
        Map<String, String> all = CKCSignUtil.signAll(bizParams,
                BlockchainEvidenceProperties.Chain.appId, BlockchainEvidenceProperties.Chain.appSecret,
                String.valueOf(Instant.now().getEpochSecond()), RandomUtil.randomString(16));
        // 公共参数与签名经 addBody 注入, 业务参数由 @DataObject 自行展开, 不重复添加
        request.addBody("appid", all.get("appid"));
        request.addBody("timestamp", all.get("timestamp"));
        request.addBody("nonce", all.get("nonce"));
        request.addBody("sign", all.get("sign"));
        return true;
    }

    /**
     * 提取请求方法的首个参数为业务参数 Map
     *
     * @param request Forest 请求对象
     * @return 业务参数 (参数缺失或类型不符返回空 Map)
     */
    private Map<String, String> extractBizParams(ForestRequest request) {
        Object argument = request.getArgument(0);
        Map<String, String> bizParams = new LinkedHashMap<>();
        if (argument instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    bizParams.put(String.valueOf(entry.getKey()), String.valueOf(entry.getValue()));
                }
            }
        }
        return bizParams;
    }
}
