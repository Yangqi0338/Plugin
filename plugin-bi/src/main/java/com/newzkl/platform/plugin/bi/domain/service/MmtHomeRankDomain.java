package com.newzkl.platform.plugin.bi.domain.service;

import com.newzkl.platform.plugin.bi.model.dto.MmtHomeScope;
import com.newzkl.platform.plugin.bi.model.dto.MmtHomeWindow;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtGoodsRankRes;
import com.newzkl.platform.plugin.bi.model.res.admin.MmtStoreRankRes;

import java.util.List;

/**
 * MMT 首页商品与店铺排行领域
 */
public interface MmtHomeRankDomain {

    /**
     * 商品销量 TOP5
     *
     * @param scope 当前小中台范围
     * @param window 统计窗口
     * @return 商品排行
     */
    List<MmtGoodsRankRes> goodsTop5(MmtHomeScope scope, MmtHomeWindow window);

    /**
     * 店铺营业额 TOP5
     *
     * @param scope 当前小中台范围
     * @param window 统计窗口
     * @param currentAccountId 当前登录管理账号，用于判定自营门店
     * @return 店铺排行
     */
    List<MmtStoreRankRes> storeTop5(MmtHomeScope scope, MmtHomeWindow window, Long currentAccountId);
}
