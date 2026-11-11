package com.newzkl.platform.plugin.openapi.domain.adapt.api;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletAreaAddress;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletBrand;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletChannelType;
import com.newzkl.platform.base.common.ddd.facade.ApiCategoryVO;
import com.newzkl.platform.base.common.ddd.facade.ApiChannelSpuRelationVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuDetailVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuStateVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.facade.MarketRpcVO;
import com.newzkl.platform.base.common.ddd.facade.SelectListApiReq;

import java.util.List;

/**
 * 商品跨域出站端口
 *
 * <p>openapi 插件对 biz-goods / biz-market 域的调用收敛于此。</p>
 *
 * @author KC
 */
public interface GoodsApi {

    /**
     * 选品列表
     *
     * @param accountId        渠道商账号主键
     * @param selectListApiReq 选品查询
     * @return 渠道商 SPU 关系分页
     */
    Page<ApiChannelSpuRelationVO> selectList(Long accountId, SelectListApiReq selectListApiReq);

    /**
     * SPU 列表
     *
     * @param accountId 账号主键
     * @param spuIdList SPU 主键列表
     * @return SPU 列表
     */
    List<ApiSpuVO> spuList(Long accountId, List<Long> spuIdList);

    /**
     * SKU 列表
     *
     * @param accountId 账号主键
     * @param spuIdList SPU 主键列表
     * @param itemCode  外部商品编码
     * @return SKU 列表
     */
    List<ApiSkuVO> skuList(Long accountId, List<Long> spuIdList, String itemCode);

    /**
     * SPU 详情
     *
     * @param accountId 账号主键
     * @param spuId     SPU 主键
     * @return SPU 详情
     */
    ApiSpuDetailVO spuDetail(Long accountId, Long spuId);

    /**
     * SPU 销售状态
     *
     * @param accountId 账号主键
     * @param spuIdList SPU 主键列表
     * @return SPU 销售状态列表
     */
    List<ApiSpuStateVO> spuSaleState(Long accountId, List<Long> spuIdList);

    /**
     * 分类列表
     *
     * @param accountId 账号主键
     * @param pid       父分类主键
     * @return 分类列表
     */
    List<ApiCategoryVO> categoryList(Long accountId, Long pid);


    /**
     * 查询客户绑定市场
     *
     * @param accountId 账号主键
     * @return 绑定市场列表
     */
    List<MarketRpcVO> queryAccountBindMarket(Long accountId);

    /**
     * 品牌分页列表
     *
     * @param accountId 账号主键
     * @param page      页码（从 1 开始）
     * @param limit     每页数量
     * @return 品牌列表
     */
    List<PalletBrand> brandList(Long accountId, int page, int limit);

    /**
     * 批量获取品牌
     *
     * @param accountId 账号主键
     * @param brandIds  品牌 ID 列表（字符串形式）
     * @return 品牌列表
     */
    List<PalletBrand> brands(Long accountId, List<String> brandIds);

    /**
     * 渠道类型列表
     *
     * @param accountId 账号主键
     * @return 渠道类型列表
     */
    List<PalletChannelType> channelTypeList(Long accountId);

    /**
     * 省市区地址列表
     *
     * @param accountId 账号主键
     * @return 地区地址列表
     */
    List<PalletAreaAddress> areaList(Long accountId);

    /**
     * store_goods 列表查询（返回完整商品信息）
     *
     * @param accountId 账号主键
     * @param req       查询条件
     * @return 商品分页（含完整 SPU + SKU 信息）
     */
    Page<ApiSpuDetailVO> storeGoodsList(Long accountId, SelectListApiReq req);
}
