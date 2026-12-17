package com.newzkl.platform.plugin.blockchain.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaUpdateWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.blockchain.domain.adapt.repository.CertificateRepository;
import com.newzkl.platform.plugin.blockchain.infrastructure.dao.CertificateDAO;
import com.newzkl.platform.plugin.blockchain.infrastructure.entity.CertificateDO;
import com.newzkl.platform.plugin.blockchain.model.dto.CertificateDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.CertificateState;
import com.newzkl.platform.plugin.blockchain.model.enums.CertificateType;
import com.newzkl.platform.plugin.blockchain.model.query.CertificateQuery;
import com.newzkl.platform.plugin.blockchain.model.update.CertificateUpdate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 证书仓储实现
 *
 * <p>收发 {@link CertificateDTO}, 内部完成 DO&lt;-&gt;DTO 转换; 一个方法只命中一次持久化 IO</p>
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class CertificateRepositoryImpl extends RepositorySupport implements CertificateRepository {

    private final CertificateDAO certificateDAO;

    @Override
    public CertificateDTO find(Long id) {
        CertificateDO entity = certificateDAO.selectById(id);
        return TransferUtils.transfer(entity, CertificateDTO.class);
    }

    @Override
    public CertificateDTO findByAccount(Long accountId, CertificateType certType) {
        if (accountId == null || certType == null) {
            return null;
        }
        CertificateDO entity = certificateDAO.selectOne(
                new BaseLambdaQueryWrapper<CertificateDO>()
                        .eq(CertificateDO::getAccountId, accountId)
                        .eq(CertificateDO::getCertType, certType)
                        .orderByDesc(CertificateDO::getId)
                        .last("limit 1"));
        return TransferUtils.transfer(entity, CertificateDTO.class);
    }

    @Override
    public Long create(CertificateDTO record) {
        CertificateDO entity = TransferUtils.transfer(record, CertificateDO.class);
        certificateDAO.insert(entity);
        return entity.getId();
    }

    @Override
    public boolean updateAudit(CertificateUpdate update) {
        if (update == null || update.getId() == null) {
            return false;
        }
        BaseLambdaUpdateWrapper<CertificateDO> lw = new BaseLambdaUpdateWrapper<>();
        lw.eq(CertificateDO::getId, update.getId());
        if (update.getExpect() != null) {
            lw.eq(CertificateDO::getAuditState, update.getExpect());
        }
        lw.set(CertificateDO::getAuditState, update.getTarget());
        if (update.getCertExpect() != null) {
            lw.eq(CertificateDO::getCertState, update.getCertExpect());
        }
        if (update.getCertTarget() != null) {
            lw.set(CertificateDO::getCertState, update.getCertTarget());
        }
        if (Boolean.TRUE.equals(update.getClearCertNo())) {
            lw.set(CertificateDO::getCertNo, null);
        }
        if (update.getAuditRefuseReason() != null) {
            lw.set(CertificateDO::getAuditRefuseReason, update.getAuditRefuseReason());
        }
        if (update.getAuditAccountId() != null) {
            lw.set(CertificateDO::getAuditAccountId, update.getAuditAccountId());
        }
        if (update.getAuditTime() != null) {
            lw.set(CertificateDO::getAuditTime, update.getAuditTime());
        }
        if (update.getSubmitTime() != null) {
            lw.set(CertificateDO::getSubmitTime, update.getSubmitTime());
        }
        if (update.getStoreCategory() != null) {
            lw.set(CertificateDO::getStoreCategory, update.getStoreCategory());
        }
        if (update.getStoreName() != null) {
            lw.set(CertificateDO::getStoreName, update.getStoreName());
        }
        if (update.getStoreAddress() != null) {
            lw.set(CertificateDO::getStoreAddress, update.getStoreAddress());
        }
        if (update.getContactPerson() != null) {
            lw.set(CertificateDO::getContactPerson, update.getContactPerson());
        }
        if (update.getContactPhone() != null) {
            lw.set(CertificateDO::getContactPhone, update.getContactPhone());
        }
        return certificateDAO.update(lw) > 0;
    }

    @Override
    public boolean writeBackCertNo(Long id, String certNo) {
        if (id == null || certNo == null) {
            return false;
        }
        BaseLambdaUpdateWrapper<CertificateDO> lw = new BaseLambdaUpdateWrapper<>();
        lw.eq(CertificateDO::getId, id)
                .eq(CertificateDO::getCertState, CertificateState.APPLYING)
                .set(CertificateDO::getCertState, CertificateState.OWNED)
                .set(CertificateDO::getCertNo, certNo);
        return certificateDAO.update(lw) > 0;
    }

    @Override
    public IPage<CertificateDTO> pageByQuery(CertificateQuery query) {
        Page<CertificateDO> source = certificateDAO.selectPage(
                RepositorySupport.page(query), certificateDAO.getLw(query));
        Page<CertificateDTO> page = new Page<>(source.getCurrent(), source.getSize(), source.getTotal());
        page.setRecords(TransferUtils.transfers(source.getRecords(), CertificateDTO.class));
        return page;
    }
}
