package com.newzkl.platform.plugin.scm.spi;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.order.domain.spi.OrderPalletSpi;
import com.newzkl.platform.base.biz.order.facade.model.api.order.ApiOrderFreightReq;
import com.newzkl.platform.base.biz.order.facade.model.api.order.ApiOrderSubmitItemReq;
import com.newzkl.platform.base.biz.order.facade.model.api.order.ApiOrderSubmitReq;
import com.newzkl.platform.base.biz.order.model.pallet.*;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.openapi.action.cmd.OrderCmd;
import com.newzkl.platform.plugin.openapi.action.cmd.GoodsCmd;
import com.newzkl.platform.plugin.scm.gateway.PlatformGateway;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 平台订单 SPI 实现
 *
 * <p>通过 PlatformGateway 调用 platform 的 openapi，负责 Pallet SPI 数据与 openapi Req 的适配转换。
 * 使用 @ConditionalOnMissingBean 确保在没有其他 OrderPalletSpi 实现（如 plugin-hdh）时才生效。</p>
 *
 * @author KC
 */
@Slf4j
@Component
@ConditionalOnMissingBean(OrderPalletSpi.class)
public class PlatformOrderSpiImpl implements OrderPalletSpi {

    @Autowired
    private PlatformGateway platformGateway;

    @Override
    public PalletFreightResult calculateFreight(PalletFreightRequest request) {
        try {
            // 1. 转换为 openapi FreightReq
            ApiOrderFreightReq req = toFreightReq(request);

            // 2. 调用 Gateway
            Long freightAmount = platformGateway.calculateFreight(req);

            // 3. 转换返回结果
            return new PalletFreightResult(
                    freightAmount != null ? Money.of(freightAmount) : Money.ZERO,
                    null,
                    null
            );
        } catch (Exception e) {
            log.error("计算运费失败，request={}", request, e);
            return new PalletFreightResult(Money.ZERO, null, null);
        }
    }

    @Override
    public PalletOrderResult createOrder(PalletOrderRequest request) {
        try {
            // 1. 转换为 openapi SubmitReq
            ApiOrderSubmitReq req = toSubmitReq(request);

            // 2. 调用 Gateway
            Map<String, Object> result = platformGateway.createOrder(req);

            if (result == null) {
                throw new RuntimeException("创建订单失败：返回结果为空");
            }

            // 3. 转换返回结果
            String palletOrderNum = (String) result.get("palletOrderNum");
            Long freightAmount = result.get("freightAmount") != null ?
                    ((Number) result.get("freightAmount")).longValue() : 0L;
            Long totalAmount = result.get("totalAmount") != null ?
                    ((Number) result.get("totalAmount")).longValue() : 0L;

            return new PalletOrderResult(
                    palletOrderNum,
                    null,
                    Money.of(freightAmount),
                    Money.of(totalAmount)
            );
        } catch (Exception e) {
            log.error("创建订单失败，request={}", request, e);
            throw new RuntimeException("创建订单失败：" + e.getMessage(), e);
        }
    }

    @Override
    public PalletOrderDetail getOrderDetail(String orderNum) {
        try {
            // 1. 构建 Cmd
            OrderCmd.OrderId req = new OrderCmd.OrderId();
            req.setOutOrderNo(orderNum);

            // 2. 调用 Gateway
            Map<String, Object> data = platformGateway.getOrderDetail(req);

            if (data == null) {
                return null;
            }

            // 3. 转换返回结果
            PalletOrderDetail detail = new PalletOrderDetail();
            detail.setPalletOrderNum((String) data.get("palletOrderNum"));
            detail.setOrderNum((String) data.get("orderNum"));

            Long freightAmount = data.get("freightAmount") != null ?
                    ((Number) data.get("freightAmount")).longValue() : 0L;
            Long totalAmount = data.get("totalAmount") != null ?
                    ((Number) data.get("totalAmount")).longValue() : 0L;

            detail.setFreightAmount(Money.of(freightAmount));
            detail.setTotalAmount(Money.of(totalAmount));

            return detail;
        } catch (Exception e) {
            log.error("获取订单详情失败，orderNum={}", orderNum, e);
            return null;
        }
    }

    @Override
    public List<PalletTrackInfo> queryTrackList(String orderNum) {
        try {
            // 1. 构建 Cmd
            OrderCmd.OrderId req = new OrderCmd.OrderId();
            req.setOutOrderNo(orderNum);

            // 2. 调用 Gateway
            List<Map<String, Object>> dataList = platformGateway.queryTrackList(req);

            if (CollUtil.isEmpty(dataList)) {
                return new ArrayList<>();
            }

            // 3. 转换返回结果
            return dataList.stream()
                    .map(item -> new PalletTrackInfo(
                            (String) item.get("time"),
                            (String) item.get("content"),
                            (String) item.get("location")
                    ))
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("查询轨迹失败，orderNum={}", orderNum, e);
            return new ArrayList<>();
        }
    }

    @Override
    public PalletAccountInfo getAccountInfo() {
        try {
            // 调用 Gateway（无入参）
            Map<String, Object> data = platformGateway.getAccountInfo();

            if (data == null) {
                return null;
            }

            PalletAccountInfo accountInfo = new PalletAccountInfo();
            accountInfo.setAccountName((String) data.get("accountName"));
            accountInfo.setBalance(data.get("balance") != null ?
                    Money.of(((Number) data.get("balance")).longValue()) : Money.ZERO);

            return accountInfo;
        } catch (Exception e) {
            log.error("获取账户信息失败", e);
            return null;
        }
    }

    // ===== 适配转换（Pallet SPI 语义 → openapi Req 语义）=====

    /**
     * 运费请求适配
     *
     * <p>pallet 用字符串省市区，openapi 用整型编码（6位）。
     * TODO: 若 platform 实际接收字符串，需调整 ApiOrderFreightReq 字段或此处映射逻辑。</p>
     */
    private ApiOrderFreightReq toFreightReq(PalletFreightRequest request) {
        ApiOrderFreightReq req = new ApiOrderFreightReq();
        req.setShipName(request.getShipName());
        // TODO: province/city/district 字符串 → 编码映射，需查区域 code
        // 当前直接置空，后续对接时补充
        List<ApiOrderSubmitItemReq> skuList = request.getSkuList().stream()
                .map(item -> {
                    ApiOrderSubmitItemReq sku = new ApiOrderSubmitItemReq();
                    // TODO: outSkuId → skuId（Long）需要本地 SPU 查询
                    sku.setCount(item.getNum());
                    return sku;
                })
                .collect(Collectors.toList());
        req.setOrderGoodsList(skuList);
        return req;
    }

    /**
     * 下单请求适配
     *
     * <p>pallet 用 PalletShipInfo，openapi 用扁平字段。
     * TODO: province/city/district 字符串 → 编码映射，需查区域 code。</p>
     */
    private ApiOrderSubmitReq toSubmitReq(PalletOrderRequest request) {
        ApiOrderSubmitReq req = new ApiOrderSubmitReq();
        PalletShipInfo shipInfo = request.getShipInfo();
        if (shipInfo != null) {
            req.setShipName(shipInfo.getShipName());
            req.setShipPhone(shipInfo.getShipPhone());
            req.setShipAddress(shipInfo.getAddress());
            // TODO: province/city/district 字符串 → 编码映射
        }
        req.setRemark(request.getRemark());

        List<ApiOrderSubmitItemReq> skuList = request.getSkuList().stream()
                .map(item -> {
                    ApiOrderSubmitItemReq sku = new ApiOrderSubmitItemReq();
                    // TODO: outSkuId → skuId（Long）需要本地 SPU 查询
                    sku.setCount(item.getNum());
                    return sku;
                })
                .collect(Collectors.toList());
        req.setOrderGoodsList(skuList);
        return req;
    }
}
