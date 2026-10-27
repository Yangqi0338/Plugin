package com.newzkl.platform.plugin.audit.application;

import java.util.Map;

/**
 * SPU 审核应用服务
 *
 * <p>SPU 审核写端点的编排入口: 串联 biz-goods 主数据读写 ({@code SpuDomain} / {@code GoodsQueryService})
 * 与本域出站端口 {@code GoodsSeatApi} (finance 商品位增减), 全链在应用服务层编排。审核态流转由
 * {@code SpuDomain} 内部 CAS 守卫 (仅合法前置态可流转), 流转失败抛错即不会触达商品位RPC,
 * 故连点/重试不会造成商品位重复扣减或返还</p>
 *
 * @author KC
 */
public interface SpuAuditService {

    /**
     * 供应商提交SPU审核
     *
     * <p>先置 auditState=AUDITING 再扣1个商品位 (submit 之后的变动, spuCode 随已提交的
     * spu 主数据取出), 商品位不足由 finance 侧抛异常拦截, 由应用服务层统一回滚。
     * 供应商身份取登录态, 不信任前端传参</p>
     *
     * @param spuId SPU主键
     * @return SPU主键
     */
    Long submit(Long spuId);

    /**
     * 平台侧SPU审核通过
     *
     * <p>置 auditState=SUCCESS 且 state=SALE 直接上架, skuSalePriceMap 非空时按平台改价刷新
     * SKU销售价与SPU价格区间</p>
     *
     * @param spuId            SPU主键
     * @param skuSalePriceMap  平台修改的 SKU 销售价
     */
    void pass(Long spuId, Map<Long, String> skuSalePriceMap);

    /**
     * 平台侧SPU审核拒绝
     *
     * <p>置 auditState=FAIL 并落拒绝原因, 同时返还供应商1个商品位</p>
     *
     * @param spuId  SPU主键
     * @param reason 拒绝原因
     */
    void refuse(Long spuId, String reason);

    /**
     * 平台侧终止SPU审核
     *
     * <p>置 auditState=STOP 使供应商可重新编辑提交, 同时返还供应商1个商品位</p>
     *
     * @param spuId SPU主键
     */
    void stop(Long spuId);
}
