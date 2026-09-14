package com.newzkl.platform.plugin.hdh.utils;

import com.newzkl.platform.plugin.hdh.HuiDingHuoApiUtils;
import com.newzkl.platform.plugin.hdh.model.req.*;
import com.newzkl.platform.plugin.hdh.model.res.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 会订货订单工具类
 * 
 * <p>封装会订货订单相关 API 调用，包括运费计算、订单创建、订单查询等。
 * 从 HuiDingHuoApiUtils 拆分而来，职责更清晰。</p>
 * 
 * @author KC
 * @since 1.0.0
 */
@Slf4j
@Component
public class HuiDingHuoOrderUtils {

    /**
     * 计算运费
     * 
     * @param request 运费计算请求
     * @return 运费计算结果
     */
    public static HuiDingHuoGetExpressFeeRes getExpressFee(HuiDingHuoGetExpressFeeReq request) {
        return HuiDingHuoApiUtils.getExpressFee(request);
    }

    /**
     * 创建订单
     * 
     * @param request 订单创建请求
     * @return 订单创建结果
     */
    public static HuiDingHuoCreateOrderRes createOrder(HuiDingHuoCreateOrderReq request) {
        return HuiDingHuoApiUtils.createOrder(request);
    }

    /**
     * 获取订单详情
     * 
     * @param request 订单查询请求
     * @return 订单详情
     */
    public static HuiDingHuoGetOrderDetailRes getOrderDetail(HuiDingHuoGetOrderDetailReq request) {
        return HuiDingHuoApiUtils.getOrderDetail(request);
    }

    /**
     * 查询包裹轨迹
     * 
     * @param request 轨迹查询请求
     * @return 轨迹列表
     */
    public static HuiDingHuoQueryTrackListRes queryTrackList(HuiDingHuoQueryTrackListReq request) {
        return HuiDingHuoApiUtils.queryTrackList(request);
    }

    /**
     * 获取账户信息
     * 
     * @param request 账户查询请求
     * @return 账户信息
     */
    public static HuiDingHuoGetAccountInfoRes getAccountInfo(HuiDingHuoGetAccountInfoReq request) {
        return HuiDingHuoApiUtils.getAccountInfo(request);
    }
}