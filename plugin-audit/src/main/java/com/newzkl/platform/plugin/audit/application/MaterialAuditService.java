package com.newzkl.platform.plugin.audit.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.facade.model.MaterialVideoVO;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;

/**
 * 视频素材审核应用服务
 *
 * @author KC
 */
public interface MaterialAuditService {

    /**
     * 分页查询审核素材
     *
     * @param command 查询条件
     * @return 审核分页
     */
    Page<MaterialVideoVO> page(MaterialQuery command);

    /**
     * 查询审核详情
     *
     * @param materialId 素材主键
     * @return 审核详情
     */
    MaterialVideoVO detail(Long materialId);

    /**
     * 通过素材审核
     *
     * @param materialId 素材主键
     */
    void pass(Long materialId);

    /**
     * 拒绝素材审核
     *
     * @param materialId 素材主键
     * @param reason 拒绝原因
     */
    void refuse(Long materialId, String reason);
}
