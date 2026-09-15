package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.domain.service.SupplierEventDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.SupplierHomeDO;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 供应商侧(supplier)BI 事件写入服务
 *
 * <p>归属账号与 SKU 个数都由生产方随事件带来(负载已含 accountId 与 skuIdList),
 * 本服务不注入商品域、不反查业务数据, 只按带符号增量落库</p>
 *
 * <p>宽表行 = 增量 delta 不是快照, 查询侧 {@code SupplierStatDomainImpl.home} 对
 * {@code on_shelf_sku_count} 做 SUM 还原当前值；增量为 0 或缺失归属账号时不落库。
 * 公共字段填充与业务日路由由 {@link BiEventWriteDomain} 统一承担</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SupplierEventDomainImpl implements SupplierEventDomain {

    private final BiEventWriteDomain eventWriteDomain;

    @Override
    public void onSkuAdd(Long accountId, Long spuId, List<Long> skuIdList, LocalDateTime occurredAt) {
        writeSkuChange(accountId, spuId, CollUtil.size(skuIdList), BiEventType.SUPPLIER_SKU_ADD, occurredAt);
    }

    @Override
    public void onSkuDelete(Long accountId, Long spuId, List<Long> skuIdList, LocalDateTime occurredAt) {
        writeSkuChange(accountId, spuId, -CollUtil.size(skuIdList), BiEventType.SUPPLIER_SKU_DELETE, occurredAt);
    }

    // ==================== 私有 ====================

    /**
     * SKU 进出在架集合的写入: 按带符号增量落库
     *
     * <p>生产端保证事件只在该 SPU 在架时投递(上下架整体进出、在架期间的 SKU 增删), 且已带上归属账号,
     * 故这里既不判状态也不反查商品域</p>
     *
     * @param delta 带符号增量, 新增为正删除为负, 为 0 不落库
     */
    private void writeSkuChange(Long accountId, Long spuId, int delta, BiEventType eventType,
                                LocalDateTime occurredAt) {
        if (delta == 0) {
            log.info("[BI][supplier] SKU 事件增量为 0, 不落库: accountId={}, spuId={}", accountId, spuId);
            return;
        }
        if (accountId == null || spuId == null) {
            log.warn("[BI][supplier] SKU 事件缺少归属账号, 跳过: accountId={}, spuId={}, eventType={}",
                    accountId, spuId, eventType);
            return;
        }
        SupplierHomeDO entity = new SupplierHomeDO();
        entity.setOnShelfSkuCount(delta);
        eventWriteDomain.write(entity, AccountEnum.Client.SUPPLIER, accountId, eventType, occurredAt);
        log.info("[BI][supplier] 在架供货SKU 变更: supplierId={}, spuId={}, eventType={}, delta={}",
                accountId, spuId, eventType, delta);
    }
}
