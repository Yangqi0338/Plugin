package com.newzkl.platform.plugin.bi.domain.adapt.api;

import com.newzkl.platform.plugin.bi.model.dto.MmtSpuBrief;
import com.newzkl.platform.plugin.bi.model.dto.MmtStoreBrief;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Map;

/**
 * MMT 首页当前值出站端口
 */
public interface MmtHomeCurrentValueApi {

    /**
     * 查询当前有效店铺数
     *
     * @return 当前未删除有效店铺数
     */
    int storeCount();

    /**
     * 批量查询商品当前资料
     *
     * @param spuIds 商品主键集合
     * @return 商品主键 -> 当前资料
     */
    Map<Long, MmtSpuBrief> spuBriefs(Collection<Long> spuIds);

    /**
     * 批量查询门店当前资料
     *
     * @param storeIds 门店主键集合
     * @param currentAccountId 当前登录管理账号，用于判定自营门店
     * @return 门店主键 -> 当前资料
     */
    Map<Long, MmtStoreBrief> storeBriefs(Collection<Long> storeIds, Long currentAccountId);

    /**
     * 批量查询门店当前在售 SPU 数
     *
     * @param storeIds 门店主键集合
     * @return 门店主键 -> 在售 SPU 数
     */
    Map<Long, Integer> listedGoodsCount(Collection<Long> storeIds);

    /**
     * 批量查询门店当前有效会员数
     *
     * @param storeIds 门店主键集合
     * @return 门店主键 -> 有效会员账号数
     */
    Map<Long, Integer> memberCount(Collection<Long> storeIds);

    /**
     * 统计待发货会员订单数
     *
     * @return 全部渠道商中待发货的会员主单数
     */
    int waitDeliveryOrderCount();

    /**
     * 统计已超时会员订单数
     *
     * @param now 当前业务时刻
     * @return 全部渠道商中已超时的会员主单数
     */
    int overdueOrderCount(LocalDateTime now);

    /**
     * 统计售后中会员订单数
     *
     * @return 全部渠道商中售后中的会员售后单数
     */
    int refundingOrderCount();

    /**
     * 统计商品售罄铺货行数
     *
     * @return 全量已上架 SPU 级铺货行中库存合计小于等于 0 的行数
     */
    int soldOutGoodsCount();
}
