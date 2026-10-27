package com.newzkl.platform.plugin.blockchain.domain.adapt.repository;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.EvidenceVerifyLogDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import com.newzkl.platform.base.common.core.model.enums.EvidenceStateEnum;
import com.newzkl.platform.plugin.blockchain.model.query.EvidenceQuery;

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
     * 按 (业务类型, 业务编号) 查存证记录
     *
     * @param bizType 存证业务类型 (幂等键半边)
     * @param bizNo   存证业务编号
     * @return 存证记录 (不存在返回 null)
     */
    BlockEvidenceDTO findByBizTypeAndBizNo(EvidenceBizType bizType, String bizNo);

    /**
     * 按 id 查存证记录
     *
     * @param id 记录 id
     * @return 存证记录 (不存在返回 null)
     */
    BlockEvidenceDTO findById(Long id);

    /**
     * 按存证编号查存证记录 (编号唯一, 核验入口键)
     *
     * @param evidenceNo 存证编号
     * @return 存证记录 (不存在返回 null)
     */
    BlockEvidenceDTO findByEvidenceNo(String evidenceNo);

    /**
     * 最近上链成功记录 (含已核验, 按上链时间倒序取前 N 条, 圈定登录人链账户)
     *
     * @param limit       限量
     * @param accountId   客户id (null 不圈定)
     * @param accountType 客户类型 (null 不圈定)
     * @return 上链成功记录列表
     */
    List<BlockEvidenceDTO> listRecentChained(int limit, Long accountId, Integer accountType);

    /**
     * 记录一次核验 (按存证编号 upsert: 首核插入, 重复核验刷新核验时间; 核验不通过不落)
     *
     * @param record 本次核验通过的存证记录
     */
    void saveVerifyLog(BlockEvidenceDTO record);

    /**
     * 核验历史最新 N 条 (按核验时间倒序, 圈定登录人链账户)
     *
     * @param limit       限量
     * @param accountId   客户id (null 不圈定)
     * @param accountType 客户类型 (null 不圈定)
     * @return 核验历史记录列表
     */
    List<EvidenceVerifyLogDTO> listRecentVerifyLogs(int limit, Long accountId, Integer accountType);

    /**
     * 插入存证记录
     *
     * @param record 存证记录
     * @return 记录 id
     */
    Long create(BlockEvidenceDTO record);

    /**
     * 按状态拉取存证记录
     *
     * @param state 存证状态
     * @param limit 限量 (null 不限量)
     * @return 记录列表
     */
    List<BlockEvidenceDTO> listByState(EvidenceStateEnum state, Integer limit);

    /**
     * 回填存证成功结果
     *
     * <p>存证编号落库时已生成, 此处仅回填摘要与链上结果</p>
     *
     * @param id          记录 id
     * @param contentHash 内容摘要 hash
     * @param chainTxHash 链上交易 hash (伪存证为 null)
     * @return 是否更新成功
     */
    boolean updateResult(Long id, String contentHash, String chainTxHash);

    /**
     * 按筛选条件分页查存证记录
     *
     * @param query 筛选条件 (bizType/bizNo/evidenceNo/userId, 含分页参数)
     * @return 存证记录分页
     */
    IPage<BlockEvidenceDTO> pageByQuery(EvidenceQuery query);

    /**
     * 回填失败信息并推进状态
     *
     * @param id         记录 id
     * @param failReason 失败原因
     * @param state      目标状态 (CHAINING 续上链中 / FAIL 终态)
     * @return 是否更新成功
     */
    boolean updateRetry(Long id, String failReason, EvidenceStateEnum state);

    /**
     * 扣费段状态推进: 条件更新 WAIT→CHAINING 并落上链费用
     *
     * <p>CAS 守卫当前状态为 WAIT, 已推进的记录返回 false 不重复扣费</p>
     *
     * @param id      记录 id
     * @param feeCent 上链费用 (分, null=免费上链)
     * @return 是否推进成功
     */
    boolean markChaining(Long id, Long feeCent);

    /**
     * 链上核验通过状态推进: 条件更新 SUCCESS→VERIFIED
     *
     * <p>CAS 守卫当前状态为 SUCCESS, 已核验/他态的记录返回 false 不重复推进</p>
     *
     * @param id 记录 id
     * @return 是否推进成功
     */
    boolean markVerified(Long id);
}
