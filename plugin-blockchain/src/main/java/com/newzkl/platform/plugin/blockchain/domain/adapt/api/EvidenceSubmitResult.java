package com.newzkl.platform.plugin.blockchain.domain.adapt.api;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 存证提交结果 (提交端口出参)
 *
 * <p>客户端提交成功的一次性回执, 上层据此回填链上交易 hash 与区块高度</p>
 *
 * @author noah
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EvidenceSubmitResult {

    /**
     * 链上交易 hash (落 block_evidence.chain_tx_hash, 伪存证为确定性伪造 hash)
     */
    private String chainTxHash;

    /**
     * 区块高度 (链上返回, 伪存证/介质未返回时为 null)
     */
    private Long blockHeight;

    /**
     * 组装提交结果
     *
     * @param chainTxHash 链上交易 hash
     * @param blockHeight 区块高度, 介质未返回传 null
     * @return 提交结果
     */
    public static EvidenceSubmitResult of(String chainTxHash, Long blockHeight) {
        return new EvidenceSubmitResult(chainTxHash, blockHeight);
    }
}
