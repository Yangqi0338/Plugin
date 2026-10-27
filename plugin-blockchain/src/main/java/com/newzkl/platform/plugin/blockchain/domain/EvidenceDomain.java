package com.newzkl.platform.plugin.blockchain.domain;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.query.EvidenceQuery;

import java.util.List;

/**
 * 知链存证领域端口
 *
 * @author noah
 */
public interface EvidenceDomain {

    /**
     * 发送前幂等创建一条待上链记录
     *
     * <p>按 (bizType, bizNo) 判重: 已存在返回 false 且不重复插入(重发场景);
     * 记录创建失败抛异常, 由调用方决定是否阻断发送</p>
     *
     * @param record 待上链记录(含 bizType/bizNo/summary)
     * @return 首次创建返回 true, 已存在返回 false
     */
    boolean preEvidence(BlockEvidenceDTO record);

    /**
     * 拉取待上链记录列表
     *
     * @param limit 限量
     * @return WAIT 状态记录列表
     */
    List<BlockEvidenceDTO> listWaiting(int limit);

    /**
     * 处理一条待上链记录
     *
     * @param record 待上链记录
     * @return true=本实例处理完成; false=被跳过
     */
    boolean process(BlockEvidenceDTO record);

    /**
     * 记录一次存证处理失败
     *
     * <p>重试次数 +1 并记录失败原因; 达到重试上限置 FAIL 终态, 否则回 WAIT 等待下轮。
     * 链上可能已提交成功, 重试经链上预查短路, 不会重复上链</p>
     *
     * @param id       记录 id
     * @param reason   失败原因
     */
    void markFail(Long id, String reason);

    /**
     * 按筛选条件分页查存证记录
     *
     * @param query 筛选条件 (bizType/bizNo/evidenceNo/userId, 含分页参数)
     * @return 存证记录分页
     */
    IPage<BlockEvidenceDTO> pageByQuery(EvidenceQuery query);
}
