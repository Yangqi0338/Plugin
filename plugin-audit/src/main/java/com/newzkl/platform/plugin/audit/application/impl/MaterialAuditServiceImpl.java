package com.newzkl.platform.plugin.audit.application.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.material.MaterialDomain;
import com.newzkl.platform.base.biz.content.facade.model.MaterialVideoVO;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import com.newzkl.platform.plugin.audit.application.MaterialAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 视频素材审核应用服务实现
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class MaterialAuditServiceImpl implements MaterialAuditService {

    private final MaterialDomain materialDomain;

    @Override
    public Page<MaterialVideoVO> page(MaterialQuery query) {
        if (CollUtil.isEmpty(query.getAuditStateList())) {
            query.setAuditStateList(List.of(AuditEnum.State.AUDITING, AuditEnum.State.SUCCESS, AuditEnum.State.FAIL));
        }
        return TransferUtils.transferPage(materialDomain.auditPage(query), MaterialVideoVO.class);
    }

    @Override
    public MaterialVideoVO detail(Long materialId) {
        MaterialQuery query = new MaterialQuery();
        query.setId(materialId);
        query.setBizType(MaterialEnum.BizType.SPU_VIDEO);
        query.setMediaType(MaterialEnum.MediaType.VIDEO);
        return TransferUtils.transfer(materialDomain.detail(query), MaterialVideoVO.class);
    }

    @Override
    public void pass(Long materialId) {
        materialDomain.passAudit(materialId);
    }

    @Override
    public void refuse(Long materialId, String reason) {
        materialDomain.refuseAudit(materialId, reason);
    }
}
