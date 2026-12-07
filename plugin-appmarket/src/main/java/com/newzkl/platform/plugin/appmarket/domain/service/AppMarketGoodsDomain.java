package com.newzkl.platform.plugin.appmarket.domain.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketGoodsCardItemDTO;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketGoodsSelectQuery;
import com.newzkl.platform.plugin.appmarket.model.res.AppMarketGoodsCardRes;
import com.newzkl.platform.plugin.appmarket.model.res.AppMarketGoodsSelectRes;

import java.util.List;

/**
 * 应用市场商品领域服务
 *
 * <p>装修选品与 C 端商品卡查询: 选品按启用且已生效的应用聚合商品并按应用 × 商品出行;
 * 商品卡按应用上下文精确匹配并组装角标与下单上下文</p>
 *
 * @author noah
 */
public interface AppMarketGoodsDomain {

    /**
     * 装修选品分页
     *
     * <p>数据源为启用且已生效应用的商品配置, 经铺货侧富化后按「应用 × 商品」出行;
     * 铺货行失效的行剔除, 结果内存分页</p>
     *
     * @param query 选品查询 (应用类型/应用ID/名称, 均可空)
     * @return 选品行分页
     */
    Page<AppMarketGoodsSelectRes> select(AppMarketGoodsSelectQuery query);

    /**
     * C 端商品卡批量查询
     *
     * <p>按「应用 × 铺货行」精确匹配启用且已生效的应用商品配置, 无效项静默跳过;
     * 角标按所属应用奖励配置与当前用户在该应用下的已购状态计算, CCI 为只读换算的预算数量;
     * 下单上下文与卡片行应用一致</p>
     *
     * @param items 商品卡片查询项 (应用ID + 铺货 SPU 行 ID)
     * @return 商品卡行列表, 按入参首次出现顺序, 重复项去重
     */
    List<AppMarketGoodsCardRes> listCards(List<AppMarketGoodsCardItemDTO> items);
}
