package com.newzkl.platform.plugin.activity.application.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.plugin.activity.model.dto.CciAwardAmountDTO;
import com.newzkl.platform.plugin.activity.model.query.CciActivityGoodsSelectQuery;
import com.newzkl.platform.plugin.activity.model.req.CciActivityGoodsListReq;
import com.newzkl.platform.plugin.activity.model.res.CciActivityGoodsSelectRes;
import com.newzkl.platform.plugin.activity.model.res.CciActivityGoodsShowRes;
import com.newzkl.platform.base.common.core.model.money.Money;

import java.util.List;

/**
 * C 端 CCI 分销活动商品服务 (编排层)
 *
 * @author noah
 */
public interface CciActivityGoodsService {

    /**
     * MMT 后台选活动商品分页
     *
     * <p>装修选择商品弹窗用, 数据源为全部进行中活动的有效商品, 商品信息取铺货侧 (queryDistributions 同源),
     * 无进行中活动返回空页不报错</p>
     *
     * @param query 选品查询 (名称模糊 + 分页)
     * @return 活动商品分页 (铺货侧富化信息)
     */
    Page<CciActivityGoodsSelectRes> select(CciActivityGoodsSelectQuery query);

    /**
     * 按铺货 SPU 行 ID 集查 C 端展示行
     *
     * <p>活动专区商品卡批量取数, 剔除无效行与不可用活动的行;
     * CCI 与佣金角标按当前用户是否买过该活动商品切换配置: 未买过 (含未登录) 按自返 (generation 0) 配置,
     * 买过按直推 (generation 1) 配置, 无对应配置显示 0 (已购判定支付过即算, 退款不回退);
     * 顺序与入参 goodsIds 一致</p>
     *
     * @param req 铺货 SPU 行 ID 集入参
     * @return 展示行列表, 无有效数据返回空列表
     */
    List<CciActivityGoodsShowRes> listByIds(CciActivityGoodsListReq req);

    /**
     * 按自返 (generation 0) 奖励配置算商品展示奖励金额
     *
     * <p>商品详情等单商品展示场景复用, 折算口径与 {@link #listByIds} 一致 (固定走自返配置, 不按已购切换);
     * 活动不可用/商品归属等前置校验由调用方负责</p>
     *
     * @param activityId 活动ID
     * @param sellPrice 商品销售价 (展示基数)
     * @return 奖励金额, 无自返奖励配置返回 null
     */
    CciAwardAmountDTO selfAwardAmounts(Long activityId, Money sellPrice);
}
