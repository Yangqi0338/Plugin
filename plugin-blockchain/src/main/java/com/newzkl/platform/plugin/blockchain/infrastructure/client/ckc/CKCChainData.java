package com.newzkl.platform.plugin.blockchain.infrastructure.client.ckc;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * CKC 链上记录数据
 *
 * <p>对应 {@code /api/order_hash/create} / {@code /api/order_hash/query} 的 data 字段;
 * 公开文档未展开完整字段, 以联调环境实际返回为准(见 plans/09 待签3)</p>
 *
 * @author noah
 */
@Data
public class CKCChainData {

    /**
     * 链上记录编号 (落 block_evidence.chain_tx_hash, 伪存证阶段为 null 的对位字段)
     *
     * @ext 字段名待联调核实, 当前按公开文档示例映射 snake_case
     */
    @JsonProperty("chain_id")
    private String chainId;

    /**
     * 区块高度 (落 block_evidence.block_height)
     *
     * @ext 字段名待联调核实, 公开文档未展开响应字段, 当前按 snake_case 惯例占位映射
     */
    @JsonProperty("block_height")
    private Long blockHeight;
}
