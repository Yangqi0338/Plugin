package com.newzkl.platform.plugin.blockchain.infrastructure.client.ckc;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.plugin.blockchain.infrastructure.client.EvidenceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 中国知链(CKC)存证客户端
 *
 * <p>{@code blockchain.evidence.chain.provider=ckc} 时激活, 替代伪存证实现;
 * 走 {@link CkcChainApi}(Forest) 提交 {@code /api/order_hash/create},
 * 返回 {@code chain_id} 落 block_evidence.chain_tx_hash。提交失败抛异常,
 * 由定时任务 {@code markFail} 重试链路兜底, 本类零重试逻辑</p>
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

    private final CkcChainApi ckcChainApi;

    @Override
    public String clientId() {
        return CLIENT_ID;
    }

    /**
     * 提交内容摘要至 CKC 平台上链
     *
     * <p>业务字段名与平台 API 对齐(snake_case): order_no=bizNo 审计锚点, hash=内容摘要,
     * meta=扩展信息 JSON(可空); meta 不放事件原文, 只放追溯定位字段(平台建议敏感场景只交摘要)</p>
     */
    @Override
    public String submit(String bizNo, String contentHash, String meta) {
        Map<String, String> bizParams = new LinkedHashMap<>();
        bizParams.put("order_no", bizNo);
        bizParams.put("hash", contentHash);
        if (StrUtil.isNotEmpty(meta)) {
            bizParams.put("meta", meta);
        }
        CKCResponse<CKCChainData> response = ckcChainApi.createOrderHash(bizParams);
        if (response == null || response.getCode() == null || response.getCode() != 200) {
            String msg = response == null ? "null response" : "code=" + response.getCode() + ", msg=" + response.getMsg();
            log.error("CKC 上链失败, bizNo : {}, {}", bizNo, msg);
            throw new IllegalStateException("CKC 上链失败: " + msg);
        }
        String chainId = response.getData() == null ? null : response.getData().getChainId();
        log.info("CKC 上链成功, bizNo : {}, chainId : {}", bizNo, chainId);
        return chainId;
    }
}
