package com.newzkl.platform.plugin.blockchain.model.update;

import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.State;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 存证记录更新参数
 *
 * <p>字段非 null 才回填; target=SUCCESS 时由实现回填存证时间并归零重试计数、清失败原因</p>
 */
@Data
@Accessors(chain = true)
public class EvidenceUpdate {

    /**
     * 记录 id (必填, null 短路返回 false)
     */
    private Long id;

    /**
     * 守卫状态 (null 不守卫)
     */
    private State expect;

    /**
     * 目标状态 (必填)
     */
    private State target;

    /**
     * 失败原因
     */
    private String failReason;

    /**
     * 上链费用 (分)
     */
    private Long feeCent;

    /**
     * 内容摘要 hash
     */
    private String contentHash;

    /**
     * 链上交易 hash
     */
    private String chainTxHash;

    /**
     * 区块高度 (上链成功链上返回, null 不回填)
     */
    private Long blockHeight;

    /**
     * 重试计数自增 (失败推进传 true)
     */
    private boolean countRetry;

    /**
     * 成功回填参数 (target=SUCCESS)
     *
     * @param id          记录 id
     * @param contentHash 内容摘要 hash
     * @param chainTxHash 链上交易 hash
     * @param blockHeight 区块高度, 介质未返回传 null
     * @return 成功回填参数
     */
    public static EvidenceUpdate success(Long id, String contentHash, String chainTxHash, Long blockHeight) {
        return new EvidenceUpdate().setId(id)
                .setTarget(State.SUCCESS)
                .setContentHash(contentHash)
                .setChainTxHash(chainTxHash)
                .setBlockHeight(blockHeight);
    }
}
