package com.newzkl.platform.plugin.blockchain.domain.adapt.repository;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.EvidenceVerifyLogDTO;
import com.newzkl.platform.plugin.blockchain.model.update.EvidenceUpdate;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.State;
import com.newzkl.platform.plugin.blockchain.model.query.EvidenceQuery;

import java.util.Collection;
import java.util.List;

/**
 * 存证记录持久化端口
 *
 * <p>收发 {@link BlockEvidenceDTO}, 屏蔽 DO/DAO 细节; 一个方法只命中一次持久化 IO</p>
 *
 * @author noah
 */
public interface EvidenceRepository {

    /**
     * 按条件查单条存证记录 (参数按需给, 全空拒绝; 不存在返回 null;
     * 按业务单据定位时 accountType 为幂等键组成, 同单按归属角色各一条)
     */
    BlockEvidenceDTO find(Long id, BizType bizType, String bizNo, Integer accountType);

    /**
     * 按存证编号查单条存证记录 (编号全局唯一; 不存在返回 null)
     */
    BlockEvidenceDTO findByEvidenceNo(String evidenceNo);

    /**
     * 按证书编号查单条存证记录 (仅证书类型存证有值, 走 idx_cert_no; 不存在返回 null)
     */
    BlockEvidenceDTO findByCertNo(String certNo);

    /**
     * 最近上链成功记录 (含已核验, 倒序取前 N 条; 圈定参数 null 不圈定)
     */
    List<BlockEvidenceDTO> listRecentChained(int limit, Long accountId, Integer accountType);

    /**
     * 按业务类型/编号集合/账户口径批量反查存证记录, 只取已上链或已核验 (三元组精确圈定, 同单按归属角色分条时
     * 命中唯一键; 一次 IN 查询, 编号集合空时不触发 IO)
     */
    List<BlockEvidenceDTO> listByBizNos(BizType bizType, Collection<String> bizNos, Integer accountType);

    /**
     * 按业务类型/编号集合/账户口径批量反查存证记录, 不过滤状态 (与 {@link #listByBizNos} 同圈定,
     * 全状态返回, 证书列表回填存证中间态用; 一次 IN 查询, 编号集合空时不触发 IO)
     */
    List<BlockEvidenceDTO> listAllByBizNos(BizType bizType, Collection<String> bizNos, Integer accountType);

    /**
     * 按聚合编号/账户口径反查存证记录, 不过滤状态 (跨业务类型聚合, 按业务发生时间正序,
     * 同刻按主键升序稳定排序; 编号空白时不触发 IO)
     */
    List<BlockEvidenceDTO> listAllByGroupNo(String bizGroupNo, Integer accountType);

    /**
     * 记录一次核验 (按存证编号 upsert: 首核插入, 重复核验刷新核验时间)
     */
    void saveVerifyLog(BlockEvidenceDTO record);

    /**
     * 核验历史最新 N 条 (按核验时间倒序; 圈定参数 null 不圈定)
     */
    List<EvidenceVerifyLogDTO> listRecentVerifyLogs(int limit, Long accountId, Integer accountType);

    Long create(BlockEvidenceDTO record);

    /**
     * 按筛选条件分页查存证记录 (按状态等值拉取走 evidenceState, 页大小即 limit)
     */
    IPage<BlockEvidenceDTO> pageByQuery(EvidenceQuery query);

    /**
     * 条件更新一行 (字段非 null 才回填, expect 非空 CAS 守卫; target=SUCCESS 回填存证时间并归零重试/清失败原因)
     *
     * @return 是否更新成功
     */
    boolean update(EvidenceUpdate update);

    /**
     * 最新区块高度 (上链成功记录 block_height 最大值, 单次聚合 IO)
     *
     * @return 最新区块高度, 无成功存证返回 null
     */
    Long latestBlockHeight();
}
