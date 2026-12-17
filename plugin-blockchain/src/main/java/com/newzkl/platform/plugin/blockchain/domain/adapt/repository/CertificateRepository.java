package com.newzkl.platform.plugin.blockchain.domain.adapt.repository;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.plugin.blockchain.model.dto.CertificateDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.CertificateState;
import com.newzkl.platform.plugin.blockchain.model.enums.CertificateType;
import com.newzkl.platform.plugin.blockchain.model.query.CertificateQuery;
import com.newzkl.platform.plugin.blockchain.model.update.CertificateUpdate;

/**
 * 证书仓储
 *
 * @author noah
 */
public interface CertificateRepository {

    /**
     * 按主键查证书
     *
     * @param id 证书 id
     * @return 证书, 未命中返回 null
     */
    CertificateDTO find(Long id);

    /**
     * 按持有人+证书类型查证书 (同账号同类型唯一, 驳回重新办理复用)
     *
     * @param accountId 持有人账号 id
     * @param certType  证书类型
     * @return 证书, 未命中返回 null
     */
    CertificateDTO findByAccount(Long accountId, CertificateType certType);

    /**
     * 新建证书
     *
     * @param record 证书
     * @return 证书 id
     */
    Long create(CertificateDTO record);

    /**
     * 审核状态 CAS 更新 (expect 非空时守卫当前状态, 未命中返回 false)
     *
     * <p>certExpect/certTarget 同步做证书处理状态 CAS 与回填, clearCertNo=true 时清空证书编号</p>
     *
     * @param update 更新参数 (target 必填, 其余非 null 才回填)
     * @return 是否更新成功
     */
    boolean updateAudit(CertificateUpdate update);

    /**
     * 上链成功回写证书编号 (CAS 申请中→已持有, 同步落证书编号=存证编号)
     *
     * @param id      证书 id
     * @param certNo  证书编号 (存证编号)
     * @return 是否更新成功, 未命中 (已已持有/已未通过/记录不存在) 返回 false
     */
    boolean writeBackCertNo(Long id, String certNo);

    /**
     * 分页查询 (提交时间倒序)
     *
     * @param query 查询条件
     * @return 分页结果
     */
    IPage<CertificateDTO> pageByQuery(CertificateQuery query);
}
