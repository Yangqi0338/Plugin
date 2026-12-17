package com.newzkl.platform.plugin.blockchain.infrastructure.client.ckc;

import com.dtflys.forest.annotation.BaseRequest;
import com.dtflys.forest.annotation.DataObject;
import com.dtflys.forest.annotation.ForestClient;
import com.dtflys.forest.annotation.LogEnabled;
import com.dtflys.forest.annotation.Post;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * CKC 平台 API (Forest 接口)
 *
 * <p>镜像 {@code HuiFuApi} 风格: base 地址与签名拦截器走配置占位符, 业务参数以
 * Map(key=平台 API 字段名, snake_case) 经 {@code @DataObject} 展开为 form 字段;
 * 公共参数 appid/timestamp/nonce/sign 由 {@link CkcSignInterceptor} 统一注入</p>
 *
 * @author noah
 */
@ForestClient
@Component
@BaseRequest(baseURL = "#{blockchain.evidence.chain.baseUrl}", interceptor = CkcSignInterceptor.class)
@LogEnabled(false)
public interface CkcChainApi {

    /**
     * 业务数据摘要上链 (POST /api/order_hash/create)
     */
    @Post(url = "/api/order_hash/create")
    CKCResponse<CKCChainData> createOrderHash(@DataObject Map<String, String> bizParams);

    /**
     * 链上记录查询 (POST /api/order_hash/query; 本期 create 已回填, 留作对账/补查扩展)
     */
    @Post(url = "/api/order_hash/query")
    CKCResponse<CKCChainData> queryOrderHash(@DataObject Map<String, String> bizParams);

    /**
     * 证书类存证上链 (POST /api/cert/create)
     *
     * <p>字段名为公开文档参考值, 以联调文档为准</p>
     */
    @Post(url = "/api/cert/create")
    CKCResponse<CKCChainData> createCert(@DataObject Map<String, String> bizParams);

    /**
     * 证书类链上记录查询 (POST /api/cert/query; 本期 create 已回填, 留作对账/补查扩展)
     */
    @Post(url = "/api/cert/query")
    CKCResponse<CKCChainData> queryCert(@DataObject Map<String, String> bizParams);
}
