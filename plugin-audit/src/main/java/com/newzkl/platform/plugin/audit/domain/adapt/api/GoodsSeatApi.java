package com.newzkl.platform.plugin.audit.domain.adapt.api;

/**
 * 商品位出站端口
 *
 * <p>SPU 审核流程的商品位扣减/返还, 经 finance {@code GoodsSeatFacade} 跨域执行。
 * 领域层只依赖本端口, RPC/Facade 细节由 infrastructure 实现承担 ——
 * 拆服务时只改实现, 端口契约不变</p>
 *
 * @author KC
 */
public interface GoodsSeatApi {

    /**
     * 供应商提交SPU审核后扣减1个商品位
     *
     * @param supplierId 供应商ID
     * @param spuCode SPU编码 (finance 记入变动记录 joinRecordKey)
     */
    void subGoodsSeatForSpuSubmit(Long supplierId, String spuCode);

    /**
     * SPU审核未通过或终止审核时返还1个商品位
     *
     * @param supplierId 供应商ID
     * @param spuCode SPU编码 (与扣减同键, 成对可核对)
     */
    void addGoodsSeatForAuditFail(Long supplierId, String spuCode);
}
