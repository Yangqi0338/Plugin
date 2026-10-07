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
     * 业务数据摘要上链
     *
     * <p>POST /api/order_hash/create, 业务字段: order_no(客户侧唯一号)/hash(摘要)/meta(扩展 JSON)</p>
     *
     * @param bizParams 业务参数(key 为平台 API 字段名)
     * @return 平台响应 (data 含链上记录编号)
     */
    @Post(url = "/api/order_hash/create")
    CKCResponse<CKCChainData> createOrderHash(@DataObject Map<String, String> bizParams);

    /**
     * 链上记录查询
     *
     * <p>POST /api/order_hash/query, 业务字段: order_no 或 chain_id 二选一;
     * 本期 create 已回填, 查询留作对账/补查扩展</p>
     *
     * @param bizParams 业务参数(key 为平台 API 字段名)
     * @return 平台响应 (data 含链上记录信息)
     */
    @Post(url = "/api/order_hash/query")
    CKCResponse<CKCChainData> queryOrderHash(@DataObject Map<String, String> bizParams);

    /**
     * 数字凭证上链
     *
     * <p>POST /api/cert/create, 公开文档业务字段(参考, 以联调文档为准):
     * title(凭证名称)/user_id(归属用户)/hash(摘要) 或 file_id/scene(场景);
     * 证书类存证 {@code CERTIFICATE_ISSUE} 走本接口</p>
     *
     * @param bizParams 业务参数(key 为平台 API 字段名)
     * @return 平台响应 (data 含链上记录编号)
     */
    @Post(url = "/api/cert/create")
    CKCResponse<CKCChainData> createCert(@DataObject Map<String, String> bizParams);

    /**
     * 数字凭证查询
     *
     * <p>POST /api/cert/query, 公开文档业务字段(参考, 以联调文档为准): cert_id;
     * 证书类存证提交前预查走本接口</p>
     *
     * @param bizParams 业务参数(key 为平台 API 字段名)
     * @return 平台响应 (data 含链上记录信息)
     */
    @Post(url = "/api/cert/query")
    CKCResponse<CKCChainData> queryCert(@DataObject Map<String, String> bizParams);
}
