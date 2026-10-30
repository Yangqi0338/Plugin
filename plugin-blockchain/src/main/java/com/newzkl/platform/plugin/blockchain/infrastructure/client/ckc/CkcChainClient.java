package com.newzkl.platform.plugin.blockchain.infrastructure.client.ckc;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.plugin.blockchain.infrastructure.client.EvidenceClient;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * 中国知链(CKC)存证客户端
 *
 * <p>提交失败抛异常, 由定时任务重试链路兜底, 本类零重试逻辑。</p>
 *
 * @author noah
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "blockchain.evidence.chain", name = "provider", havingValue = "ckc")
public class CkcChainClient implements EvidenceClient {

    /**
     * 客户端标识
     */
    private static final String CLIENT_ID = "ckc";

    /**
     * 链展示名
     */
    private static final String CHAIN_NAME = "中国知链CKC主网";

    private final CkcChainApi ckcChainApi;

    @Override
    public String clientId() {
        return CLIENT_ID;
    }

    @Override
    public String chainName() {
        return CHAIN_NAME;
    }

    /**
     * 提交内容摘要至 CKC 平台上链
     *
     * <p>order_hash 通道业务字段与平台 API 对齐(snake_case): order_no=evidenceNo 审计锚点,
     * hash=内容摘要, meta=扩展信息 JSON(可空); meta 不放事件原文, 只放追溯定位字段
     * (平台建议敏感场景只交摘要)</p>
     */
    @Override
    public String submit(BizType bizType, String evidenceNo, String contentHash, String meta) {
        return submitOrderHash(evidenceNo, contentHash, meta);
    }

    /**
     * 按存证编号预查链上交易 hash
     *
     * <p>查询异常或非 200 响应均按"链上不存在"处理返回 empty, 不阻断提交路径;
     * 重复上链由介质侧唯一编号幂等兜底</p>
     */
    @Override
    public Optional<String> queryChainTxHash(BizType bizType, String evidenceNo) {
        Map<String, String> bizParams = new LinkedHashMap<>();
        bizParams.put("order_no", evidenceNo);
        CKCResponse<CKCChainData> response = ckcChainApi.queryOrderHash(bizParams);
        if (response == null || response.getCode() == null || response.getCode() != 200) {
            String msg = response == null ? "null response" : "code=" + response.getCode() + ", msg=" + response.getMsg();
            log.warn("CKC 预查未命中或失败, 按链上不存在继续提交, evidenceNo : {}, {}", evidenceNo, msg);
            return Optional.empty();
        }
        return Optional.ofNullable(response.getData() == null ? null : response.getData().getChainId());
    }

    /**
     * 通用摘要上链 (/api/order_hash/create)
     *
     * @param evidenceNo  存证编号 (链侧唯一编号)
     * @param contentHash 内容摘要 hash
     * @param meta        扩展信息 JSON (可空)
     * @return 链上交易 hash
     */
    private String submitOrderHash(String evidenceNo, String contentHash, String meta) {
        Map<String, String> bizParams = new LinkedHashMap<>();
        bizParams.put("order_no", evidenceNo);
        bizParams.put("hash", contentHash);
        if (StrUtil.isNotEmpty(meta)) {
            bizParams.put("meta", meta);
        }
        CKCResponse<CKCChainData> response = ckcChainApi.createOrderHash(bizParams);
        return checkSubmit(response, evidenceNo);
    }

    /**
     * 校验提交响应并取链上记录编号
     *
     * @param response   平台响应
     * @param evidenceNo 存证编号 (日志定位)
     * @return 链上交易 hash
     */
    private String checkSubmit(CKCResponse<CKCChainData> response, String evidenceNo) {
        if (response == null || response.getCode() == null || response.getCode() != 200) {
            String msg = response == null ? "null response" : "code=" + response.getCode() + ", msg=" + response.getMsg();
            log.error("CKC 上链失败, evidenceNo : {}, {}", evidenceNo, msg);
            throw new IllegalStateException("CKC 上链失败: " + msg);
        }
        String chainId = response.getData() == null ? null : response.getData().getChainId();
        log.info("CKC 上链成功, evidenceNo : {}, chainId : {}", evidenceNo, chainId);
        return chainId;
    }
}
