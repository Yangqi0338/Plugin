package com.newzkl.platform.plugin.hdh.utils;

import com.newzkl.platform.plugin.hdh.HuiDingHuoApiUtils;
import com.newzkl.platform.plugin.hdh.model.req.*;
import com.newzkl.platform.plugin.hdh.model.res.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 会订货商品工具类
 * 
 * <p>封装会订货商品相关 API 调用，包括商品查询、类目管理、品牌管理等。
 * 从 HuiDingHuoApiUtils 拆分而来，职责更清晰。</p>
 * 
 * @author KC
 * @since 1.0.0
 */
@Slf4j
@Component
public class HuiDingHuoGoodsUtils {

    /**
     * 根据商品ID获取商品信息
     * 
     * @param request 商品查询请求
     * @return 商品详情
     */
    public static HuiDingHuoProductDetailRes getProductById(HuiDingHuoProductGetReq request) {
        return HuiDingHuoApiUtils.getProductById(request);
    }

    /**
     * 批量获取商品信息
     * 
     * @param request 批量查询请求
     * @return 商品列表
     */
    public static HuiDingHuoProductBatchRes batchGetProducts(HuiDingHuoProductBatchGetReq request) {
        return HuiDingHuoApiUtils.batchGetProducts(request);
    }

    /**
     * 获取类目列表
     * 
     * @param request 类目查询请求
     * @return 类目列表
     */
    public static HuiDingHuoGetCategoryListRes getCategoryList(HuiDingHuoGetCategoryListReq request) {
        return HuiDingHuoApiUtils.getCategoryList(request);
    }

    /**
     * 获取渠道类型列表
     * 
     * @param request 渠道类型查询请求
     * @return 渠道类型列表
     */
    public static HuiDingHuoGetChannelTypeListRes getChannelTypeList(HuiDingHuoGetChannelTypeListReq request) {
        return HuiDingHuoApiUtils.getChannelTypeList(request);
    }

    /**
     * 获取品牌列表
     * 
     * @param request 品牌列表查询请求
     * @return 品牌列表
     */
    public static HuiDingHuoGetBrandListRes getBrandList(HuiDingHuoGetBrandListReq request) {
        return HuiDingHuoApiUtils.getBrandList(request);
    }

    /**
     * 根据品牌ID获取品牌信息
     * 
     * @param request 品牌查询请求
     * @return 品牌列表
     */
    public static HuiDingHuoGetBrandsRes getBrands(HuiDingHuoGetBrandsReq request) {
        return HuiDingHuoApiUtils.getBrands(request);
    }

    /**
     * 获取省份地区列表
     * 
     * @param request 地区查询请求
     * @return 地区列表
     */
    public static HuiDingHuoAreaAddressListRes getAreaAddressList(HuiDingHuoAreaAddressListReq request) {
        return HuiDingHuoApiUtils.getAreaAddressList(request);
    }
}