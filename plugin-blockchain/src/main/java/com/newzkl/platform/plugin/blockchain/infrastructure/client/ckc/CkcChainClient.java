package com.newzkl.platform.plugin.blockchain.infrastructure.client.ckc;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.EvidenceSubmitResult;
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
     * 提交内容摘要至 CKC 平台上链 (order_hash 通道, snake_case 与平台 API 对齐; meta 只放追溯定位字段)
     */
    @Override
    public EvidenceSubmitResult submit(BizType bizType, String evidenceNo, String contentHash, String meta) {
        return submitOrderHash(evidenceNo, contentHash, meta);
    }

    /**
     * 按存证编号预查链上交易 hash (异常/非 200 均按链上不存在返回 empty, 不阻断提交路径)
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
     */
    private EvidenceSubmitResult submitOrderHash(String evidenceNo, String contentHash, String meta) {
        Map<String, String> bizParams = new LinkedHashMap<>();
        bizParams.put("order_no", evidenceNo);
        bizParams.put("hash", contentHash);
        if (StrUtil.isNotEmpty(meta)) {
            bizParams.put("meta", meta);
        }
        CKCResponse<CKCChainData> response = ckcChainApi.createOrderHash(bizParams);
        return checkSubmit(response, evidenceNo);
    }

    private EvidenceSubmitResult checkSubmit(CKCResponse<CKCChainData> response, String evidenceNo) {
        if (response == null || response.getCode() == null || response.getCode() != 200) {
            String msg = response == null ? "null response" : "code=" + response.getCode() + ", msg=" + response.getMsg();
            log.error("CKC 上链失败, evidenceNo : {}, {}", evidenceNo, msg);
            throw new IllegalStateException("CKC 上链失败: " + msg);
        }
        CKCChainData data = response.getData();
        String chainId = data == null ? null : data.getChainId();
        Long blockHeight = data == null ? null : data.getBlockHeight();
        log.info("CKC 上链成功, evidenceNo : {}, chainId : {}, blockHeight : {}", evidenceNo, chainId, blockHeight);
        return EvidenceSubmitResult.of(chainId, blockHeight);
    }
}
