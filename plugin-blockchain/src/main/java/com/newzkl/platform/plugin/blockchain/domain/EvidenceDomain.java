package com.newzkl.platform.plugin.blockchain.domain;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.EvidenceVerifyDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.EvidenceVerifyLogDTO;
import com.newzkl.platform.plugin.blockchain.model.query.EvidenceQuery;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 知链存证领域端口
 *
 * @author noah
 */
public interface EvidenceDomain {
    /**
     * 分页查存证记录 (控制台列表, 其余筛选条件不生效)
     */
    IPage<BlockEvidenceDTO> pageByQuery(EvidenceQuery query);

    /**
     * 批量查存证展示记录 (bizType+accountType+bizNo 精确圈定, 同单多条取 id 最大一条,
     * 编号→记录映射; 编号集合空时返回空 Map 不触发 IO; 上链成功记录走 hash 缓存有效期
     * 10 分钟, 未上链记录实时查库读最新值)
     *
     * @param bizType     存证业务类型
     * @param bizNos      存证业务编号集合
     * @param accountType 存证归属链账户口径 (block_evidence.account_type 编码)
     * @return 业务编号 → 存证记录
     */
    Map<String, BlockEvidenceDTO> viewByBizNos(BizType bizType, Collection<String> bizNos, Integer accountType);

    /**
     * 按聚合编号查存证展示记录 (全状态含待上链, 业务发生时间正序同刻按主键升序; 实时查库不走缓存,
     * 待上链/上链中状态实时变化不能读旧值)
     *
     * @param bizGroupNo  存证业务聚合编号 (订单=平台交易单号, 商品=SPU主键)
     * @param accountType 存证归属链账户口径 (block_evidence.account_type 编码)
     * @return 存证记录列表 (业务发生时间正序; 编号空白返回空列表)
     */
    List<BlockEvidenceDTO> listByGroupNo(String bizGroupNo, Integer accountType);

    /**
     * 发送前幂等创建一条待上链记录 (按 bizType+bizNo+accountType 判重, 已存在返回 false)
     */
    boolean preEvidence(BlockEvidenceDTO record);

    /**
     * MQ 同步发送前钩子
     */
    int interceptMessageSend(String tag, String message);


    /**
     * 扣次段: 扫描待上链记录逐条加锁推进
     *
     * @return 本轮扫到并处理的记录条数
     */
    int processCharge();

    /**
     * 上链段: 扫描上链中记录逐条提交
     *
     * @return 本轮扫到并处理的记录条数
     */
    int processOnChain();

    /**
     * 手动重新上链 (上链失败 → 上链成功, 同步; 扣次+上链+回填同一事务, 失败整体回滚留 FAIL)
     */
    void manualRetry(Long id);

    /**
     * 链上核验 (已上链 → 已核验, 同步; 回查链上 hash 与本地一致才推进, 已核验重复核验=查询语义)
     *
     * @return 核验结果
     */
    EvidenceVerifyDTO verify(Long id);

    /**
     * 按编号核验存证 (存证编号/证书编号单字段自适应: 先按存证编号查, 未命中再按证书编号查;
     * 归属校验同 {@link #verify(Long)}, 非平台仅可核验自己链账户的记录)
     *
     * @param no 存证编号 (CKC-yyyymmdd-序号) 或证书编号 (证书类型存证的摘要哈希)
     * @return 核验结果
     */
    EvidenceVerifyDTO verifyByNo(String no);

    /**
     * 最近上链成功记录 (含已核验, 倒序取前 10 条; 平台查全量, 非平台圈定登录人)
     */
    List<BlockEvidenceDTO> listRecentChained();

    /**
     * 核验历史最新记录 (倒序取前 10 条, 圈定口径同 {@link #listRecentChained()})
     */
    List<EvidenceVerifyLogDTO> listRecentVerifyLogs();

    /**
     * 当前区块高度 (上链成功记录 block_height 最大值)
     *
     * @return 最新区块高度, 无成功存证返回 null
     */
    Long latestBlockHeight();
}
