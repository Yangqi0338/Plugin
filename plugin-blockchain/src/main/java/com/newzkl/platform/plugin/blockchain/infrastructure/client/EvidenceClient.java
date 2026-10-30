package com.newzkl.platform.plugin.blockchain.infrastructure.client;

import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;

/**
 * 存证底层客户端 SPI (内部)
 *
 * <p>抽象"把内容 hash 提交到存证介质"这一步。实现类按
 * {@code blockchain.evidence.chain.provider} 条件装配 (mysql=伪存证默认 / ckc=中国知链),
 * 换链只增删实现类, 调用方与上层 domain 零改动</p>
 *
 * @author noah
 */
public interface EvidenceClient {

    /**
     * 客户端标识 (落 block_evidence.client_id, 供追溯存证介质; 兼作存证编号前缀的大写来源)
     *
     * @return 客户端标识
     */
    String clientId();

    /**
     * 链展示名 (核验结果卡片展示用)
     *
     * @return 链展示名 (伪存证不出链, 返回 null)
     */
    String chainName();

    /**
     * 提交内容 hash 到存证介质
     *
     * <p>伪存证实现不实际提交, 返回确定性伪造交易 hash (联调用); 真链阶段按业务类型路由平台接口
     * (如 CKC 证书类走 /api/cert/create, 其余走 /api/order_hash/create)</p>
     *
     * @param bizType     存证业务类型 (路由介质侧接口用)
     * @param evidenceNo  存证编号 (链侧唯一编号/审计锚点, 与预查幂等键一致)
     * @param contentHash 内容摘要 hash
     * @param meta        扩展信息 JSON (可空; 追溯定位字段, 不放原文)
     * @return 链上交易 hash
     */
    String submit(BizType bizType, String evidenceNo, String contentHash, String meta);

    /**
     * 按存证编号查询链上交易 hash (提交前预查, 防中断后重复上链)
     *
     * <p>伪存证实现返回与提交一致的派生 hash; 真链实现查询失败(介质异常/编号未上链)返回 empty,
     * 不阻断提交路径, 由介质侧唯一编号幂等兜底</p>
     *
     * @param bizType    存证业务类型 (路由介质侧查询接口用)
     * @param evidenceNo 存证编号
     * @return 链上交易 hash (empty 表示链上不存在)
     */
    default java.util.Optional<String> queryChainTxHash(BizType bizType, String evidenceNo) {
        return java.util.Optional.empty();
    }
}
