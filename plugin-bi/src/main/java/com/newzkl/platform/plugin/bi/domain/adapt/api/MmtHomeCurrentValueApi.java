package com.newzkl.platform.plugin.bi.domain.adapt.api;

import com.newzkl.platform.plugin.bi.model.dto.MmtHomeScope;
import com.newzkl.platform.plugin.bi.model.dto.MmtSpuBrief;
import com.newzkl.platform.plugin.bi.model.dto.MmtStoreBrief;

import java.util.Collection;
import java.util.Map;

/**
 * MMT 首页当前值出站端口
 */
public interface MmtHomeCurrentValueApi {

    /**
     * 查询当前有效店铺数
     *
     * @param scope 当前小中台范围
     * @return 当前未删除有效店铺数
     */
    int storeCount(MmtHomeScope scope);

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
}
