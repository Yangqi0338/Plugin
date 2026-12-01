package com.newzkl.platform.plugin.activity.domain.adapt.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.plugin.activity.model.dto.CciChannelGoodsDTO;
import com.newzkl.platform.plugin.activity.model.query.CciChannelGoodsQuery;

/**
 * 活动域调用门店域铺货选品能力的出站端口 (CCI 分销活动专用)
 *
 * <p>自 biz-market StoreGoodsApi 拆分: 渠道选品两方法仅 CCI 活动使用, 随活动域迁入插件;
 * 渠道铺货通用三方法仍留 biz-market (relation 子包共用)</p>
 *
 * @author noah
 */
public interface CciStoreGoodsApi {

    /**
     * 渠道商已选品分页 (CCI 分销活动选品弹窗)
     *
     * @param query 选品查询 (渠道商 + 名称/状态/分类筛选)
     * @return 已选 SPU 分页
     */
    Page<CciChannelGoodsDTO> pageChannelSelectedSpu(CciChannelGoodsQuery query);

    /**
     * 按渠道商与 SPU 集分页查铺货富化明细 (queryDistributions 同源)
     *
     * <p>CCI 活动商品展示与选品弹窗共用, 商品信息取渠道商铺货行而非活动快照</p>
     *
     * @param query 渠道商/SPU 集/名称/分页查询
     * @return 铺货富化明细分页, 无数据返回空分页
     */
    Page<StoreGoodsDetailRpcVO> pageChannelSpuDetail(CciChannelGoodsQuery query);
}
