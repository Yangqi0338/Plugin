package com.newzkl.platform.plugin.hdh.spi;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.biz.order.domain.spi.OrderPalletSpi;
import com.newzkl.platform.base.biz.order.model.pallet.*;
import com.newzkl.platform.plugin.hdh.model.req.*;
import com.newzkl.platform.plugin.hdh.model.res.*;
import com.newzkl.platform.plugin.hdh.utils.HuiDingHuoOrderUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 会订货订单 SPI 实现
 *
 * <p>使用 @ConditionalOnMissingBean 确保与 plugin-scm 的实现互斥。
 * 优先使用会订货实现（通过 bean name 排序，hdh 字母序在 platform 前）。</p>
 *
 * @author KC
 */
@Slf4j
@Component
@ConditionalOnMissingBean(name = "platformOrderSpiImpl")
public class HuiDingHuoOrderSpiImpl implements OrderPalletSpi {

    /**
     * 元转分
     */
    private static BigDecimal yuanToCent(Money money) {
        return money != null ? money.getAmount().multiply(new BigDecimal(100)) : null;
    }

    @Override
    public PalletFreightResult calculateFreight(PalletFreightRequest request) {
        try {
            HuiDingHuoGetExpressFeeReq feeReq = new HuiDingHuoGetExpressFeeReq();
            feeReq.setProvince(request.getProvince());
            feeReq.setCity(request.getCity());
            feeReq.setDistrict(request.getDistrict());
            feeReq.setShipName(request.getShipName());

            List<HuiDingHuoGetExpressFeeReq.SkuItem> skuList = request.getSkuList().stream()
                    .map(item -> new HuiDingHuoGetExpressFeeReq.SkuItem(
                            item.getOutSpuId(),
                            item.getOutSkuId(),
                            item.getChannelType(),
                            item.getItemCode(),
                            item.getNum()
                    ))
                    .collect(Collectors.toList());
            feeReq.setSkuList(skuList);

            HuiDingHuoGetExpressFeeRes response = HuiDingHuoOrderUtils.getExpressFee(feeReq);

            if (response == null || response.getData() == null) {
                return new PalletFreightResult(Money.ZERO, null, null);
            }

            // 三方返回元，转分
            Money freightAmount = Money.of(response.getData().getExpAmount().multiply(new BigDecimal(100)));

            return new PalletFreightResult(freightAmount, null, null);
        } catch (Exception e) {
            log.error("计算运费失败，request={}", request, e);
            return new PalletFreightResult(Money.ZERO, null, null);
        }
    }

    @Override
    public PalletOrderResult createOrder(PalletOrderRequest request) {
        try {
            HuiDingHuoCreateOrderReq orderReq = new HuiDingHuoCreateOrderReq();
            orderReq.setName(request.getShipInfo().getShipName());
            orderReq.setPhone(request.getShipInfo().getShipPhone());
            orderReq.setProvince(request.getShipInfo().getProvince());
            orderReq.setCity(request.getShipInfo().getCity());
            orderReq.setDistrict(request.getShipInfo().getDistrict());
            orderReq.setAddress(request.getShipInfo().getAddress());
            orderReq.setUserOrderNum(request.getOrderNum());
            orderReq.setDesc(request.getRemark());

            // 构建商品列表
            List<HuiDingHuoCreateOrderReq.SkuItem> skuList = request.getSkuList().stream()
                    .map(item -> {
                        HuiDingHuoCreateOrderReq.SkuItem skuItem = new HuiDingHuoCreateOrderReq.SkuItem();
                        skuItem.setItemId(item.getOutSpuId());
                        skuItem.setSkuId(item.getOutSkuId());
                        skuItem.setChannelType(item.getChannelType());
                        skuItem.setItemCode(item.getItemCode());
                        skuItem.setBuyNum(item.getNum());
                        skuItem.setPrice(yuanToCent(item.getPrice()));
                        return skuItem;
                    })
                    .collect(Collectors.toList());
            orderReq.setSkuList(skuList);

            HuiDingHuoCreateOrderRes response = HuiDingHuoOrderUtils.createOrder(orderReq);

            if (response == null || response.getData() == null) {
                throw new RuntimeException("创建订单失败，响应为空");
            }

            Money freightAmount = response.getData().getExpAmount() != null ?
                    Money.of(response.getData().getExpAmount().multiply(new BigDecimal(100))) : Money.ZERO;

            return new PalletOrderResult(
                    response.getData().getOrderNum(),
                    null, // orderState 三方不返回
                    freightAmount,
                    null // totalAmount 三方不返回
            );
        } catch (Exception e) {
            log.error("创建订单失败，request={}", request, e);
            throw new RuntimeException("创建订单失败：" + e.getMessage(), e);
        }
    }

    @Override
    public PalletOrderDetail getOrderDetail(String orderNum) {
        try {
            HuiDingHuoGetOrderDetailReq request = new HuiDingHuoGetOrderDetailReq();
            request.setOrderNum(orderNum);
            HuiDingHuoGetOrderDetailRes response = HuiDingHuoOrderUtils.getOrderDetail(request);

            if (response == null || response.getData() == null) {
                return null;
            }

            HuiDingHuoGetOrderDetailRes.OrderDetail data = response.getData();
            HuiDingHuoGetOrderDetailRes.FeeInfo feeInfo = data.getFeeInfo();

            PalletOrderDetail detail = new PalletOrderDetail();
            detail.setPalletOrderNum(data.getOrderNum());
            detail.setOrderNum(data.getUserOrderNum());

            if (feeInfo != null) {
                detail.setFreightAmount(feeInfo.getExpAmount() != null ?
                        Money.of(feeInfo.getExpAmount().multiply(new BigDecimal(100))) : Money.ZERO);
                detail.setTotalAmount(feeInfo.getPayAmount() != null ?
                        Money.of(feeInfo.getPayAmount().multiply(new BigDecimal(100))) : Money.ZERO);
            }

            return detail;
        } catch (Exception e) {
            log.error("获取订单详情失败，orderNum={}", orderNum, e);
            return null;
        }
    }

    @Override
    public List<PalletTrackInfo> queryTrackList(String orderNum) {
        // 会订货暂不支持轨迹查询
        return new ArrayList<>();
    }

    @Override
    public PalletAccountInfo getAccountInfo() {
        // 会订货暂不支持账户查询
        return null;
    }
}