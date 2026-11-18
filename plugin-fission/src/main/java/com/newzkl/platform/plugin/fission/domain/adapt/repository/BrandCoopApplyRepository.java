package com.newzkl.platform.plugin.fission.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.fission.model.dto.BrandCoopApply;
import com.newzkl.platform.plugin.fission.model.dto.BrandCoopApplyProduct;
import com.newzkl.platform.plugin.fission.model.query.BrandCoopApplyQuery;

import java.util.List;

/**
 * 品牌共建申请仓储
 *
 * <p>方法单一持久化动作铁律: 一次申请主单/一次产品批存/一次分页查/一次单查各成方法,
 * 申请单+产品的组装上移 domain service 编排</p>
 *
 * @author noah
 */
public interface BrandCoopApplyRepository {

    /**
     * 保存品牌共建申请主单
     *
     * @param apply 申请单 (产品列表外置, 不落主单)
     * @return 申请单主键
     */
    Long applySave(BrandCoopApply apply);

    /**
     * 编辑品牌共建申请主单
     *
     * <p>审核态流转专用 (按主键更新非空字段)</p>
     *
     * @param apply 申请单 (id 必填)
     * @return 影响行数
     */
    int applyEdit(BrandCoopApply apply);

    /**
     * 批量保存产品资料
     *
     * @param products 产品资料列表 (applyId 已回填)
     */
    void productSave(List<BrandCoopApplyProduct> products);

    /**
     * 分页查询品牌共建申请
     *
     * @param query 查询条件
     * @return 分页结果 (不含产品列表)
     */
    Page<BrandCoopApply> applyPage(BrandCoopApplyQuery query);

    /**
     * 按主键查申请单
     *
     * @param applyId 申请单主键
     * @return 申请单, 无则 null
     */
    BrandCoopApply apply(Long applyId);

    /**
     * 按申请单查产品资料列表
     *
     * @param applyId 申请单主键
     * @return 产品资料列表, 无则空列表
     */
    List<BrandCoopApplyProduct> productList(Long applyId);

    /**
     * 账号下是否存在待审核申请
     *
     * @param accountId 供应商账号ID
     * @return true=存在待审核申请
     */
    boolean existsAuditing(Long accountId);
}
