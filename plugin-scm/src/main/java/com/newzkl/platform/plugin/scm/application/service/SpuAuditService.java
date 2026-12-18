package com.newzkl.platform.plugin.scm.application.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.biz.goods.model.goods.res.spu.SpuAuditRes;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;

import java.util.Map;

/**
 * SPU 审核服务（SCM 入口）
 *
 * @author KC
 */
public interface SpuAuditService {

    /**
     * 查询当前渠道供应商待审核商品
     *
     * @param query 商品筛选条件
     * @return 待审商品分页
     */
    Page<SpuAuditRes> pendingPage(SpuQuery query);

    /**
     * 查询待审商品详情
     *
     * @param spuId 平台原始商品 ID
     * @return 待审商品详情
     */
    SpuVO pendingDetail(Long spuId);

    /**
     * 校验本地商品是否允许普通取消选品
     *
     * @param goodsId 本地商品 ID
     */
    void checkCancelable(Long goodsId);

    /**
     * 渠道侧审核通过供应商提交的 SPU
     *
     * @param spuId      SPU ID
     * @param supplierId 供应商账号 ID，未传时以 P 返回的归属为准
     * @param skuSalePriceMap 渠道侧调整的 SKU 销售价
     */
    void approveSupplierSpu(Long spuId, Long supplierId, Map<Long, String> skuSalePriceMap);

    /**
     * 渠道侧审核拒绝供应商提交的 SPU
     *
     * @param spuId      SPU ID
     * @param supplierId 供应商账号 ID，未传时以 P 返回的归属为准
     * @param reason     拒绝原因
     */
    void rejectSupplierSpu(Long spuId, Long supplierId, String reason);
}
