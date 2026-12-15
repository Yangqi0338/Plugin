package com.newzkl.platform.plugin.hdh.utils;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty.ThirdPartyGoodsSnapshotDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty.ThirdPartySkuChannelSnapshotDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty.ThirdPartySkuSnapshotDTO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuSaleAttributeVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.goods.PalletGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum;
import com.newzkl.platform.plugin.hdh.model.Item;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 会订货商品报文转商品同步快照
 *
 * <p>只映射会订货自有字段, 不携带平台分类/品牌/采购价等平台专属字段</p>
 *
 * @author KC
 */
public final class HuiDingHuoGoodsSnapshotConverter {

    private HuiDingHuoGoodsSnapshotConverter() {
    }

    /**
     * 会订货商品转同步快照
     *
     * @param item 会订货商品
     * @return 同步快照; 入参为空返回 null
     */
    public static ThirdPartyGoodsSnapshotDTO toSnapshot(Item item) {
        if (item == null) {
            return null;
        }
        ThirdPartyGoodsSnapshotDTO snapshot = new ThirdPartyGoodsSnapshotDTO();
        snapshot.setOutSpuId(item.getId());
        snapshot.setPlatformType(PlatformTypeEnum.HUI_DING_HUO);
        snapshot.setOutState(PalletGoodsEnum.OutState.getByCode(item.getShelfStatus()));
        snapshot.setIsDelete(CommonEnum.YesOrNo.getByCode(item.getIsDelete()));
        snapshot.setName(item.getName());
        snapshot.setOriginalName(item.getOriginalName());
        snapshot.setImageList(cleanUrls(item.getImageList()));
        snapshot.setRichDesc(item.getRichDesc());
        snapshot.setSellingPoints(item.getSellingPoints());
        snapshot.setSkuList(toSkuSnapshotList(item));
        return snapshot;
    }

    /**
     * 转换 SKU 快照列表
     */
    private static List<ThirdPartySkuSnapshotDTO> toSkuSnapshotList(Item item) {
        if (CollUtil.isEmpty(item.getSkuList())) {
            return List.of();
        }
        List<ThirdPartySkuSnapshotDTO> skuList = new ArrayList<>(item.getSkuList().size());
        for (Item.Sku sku : item.getSkuList()) {
            if (sku == null || StrUtil.isBlank(sku.getSkuId())) {
                continue;
            }
            ThirdPartySkuSnapshotDTO skuSnapshot = new ThirdPartySkuSnapshotDTO();
            skuSnapshot.setOutSkuId(sku.getSkuId());
            skuSnapshot.setImg(resolveSkuImg(sku));
            skuSnapshot.setSaleAttributes(toSaleAttributes(sku));
            skuSnapshot.setUnit(buildUnit(sku));
            skuSnapshot.setChannels(toChannelSnapshotList(sku));
            skuList.add(skuSnapshot);
        }
        return skuList;
    }

    /**
     * 转换规格属性, 保留选品时使用的件数属性口径
     */
    private static List<SkuSaleAttributeVO> toSaleAttributes(Item.Sku sku) {
        List<SkuSaleAttributeVO> attributeList = new ArrayList<>();
        if (CollUtil.isNotEmpty(sku.getSkuValues())) {
            for (Item.SkuDetailValue skuValue : sku.getSkuValues()) {
                SkuSaleAttributeVO attribute = new SkuSaleAttributeVO();
                attribute.setName(skuValue.getSkuName());
                attribute.setValue(skuValue.getSkuValue());
                attributeList.add(attribute);
            }
        }
        String unit = buildUnit(sku);
        if (StrUtil.isNotBlank(unit)) {
            SkuSaleAttributeVO unitAttribute = new SkuSaleAttributeVO();
            unitAttribute.setName("件数");
            unitAttribute.setValue(unit);
            attributeList.add(unitAttribute);
        }
        return attributeList;
    }

    /**
     * 转换渠道快照
     */
    private static List<ThirdPartySkuChannelSnapshotDTO> toChannelSnapshotList(Item.Sku sku) {
        if (CollUtil.isEmpty(sku.getSkuChannels())) {
            return List.of();
        }
        List<ThirdPartySkuChannelSnapshotDTO> channels = new ArrayList<>(sku.getSkuChannels().size());
        for (Item.SkuChannel skuChannel : sku.getSkuChannels()) {
            if (skuChannel == null || StrUtil.isBlank(skuChannel.getChannelType())) {
                continue;
            }
            ThirdPartySkuChannelSnapshotDTO channel = new ThirdPartySkuChannelSnapshotDTO();
            channel.setChannelType(skuChannel.getChannelType());
            channel.setSupplyPrice(toMoney(skuChannel.getPrice()));
            channel.setMarketPrice(toMoney(skuChannel.getOriginalPrice()));
            channel.setSalesStatus(PalletGoodsEnum.OutState.getByCode(skuChannel.getSalesStatus()));
            channel.setItemCode(skuChannel.getItemCode());
            channel.setMinBuyNum(skuChannel.getMinBuyNum());
            channels.add(channel);
        }
        return channels;
    }

    /**
     * 解析 SKU 图片, 优先规格图
     */
    private static String resolveSkuImg(Item.Sku sku) {
        if (CollUtil.isEmpty(sku.getSkuValues())) {
            return null;
        }
        return sku.getSkuValues().stream()
                .map(Item.SkuDetailValue::getImageUrl)
                .filter(StrUtil::isNotBlank)
                .map(HuiDingHuoGoodsSnapshotConverter::cleanUrl)
                .findFirst()
                .orElse(null);
    }

    /**
     * 拼装单位与数量, 与选品口径一致
     */
    private static String buildUnit(Item.Sku sku) {
        if (StrUtil.isBlank(sku.getUnit())) {
            return null;
        }
        return (sku.getUnitQuantity() == null ? "" : sku.getUnitQuantity()) + sku.getUnit();
    }

    /**
     * 清理图片地址中的反引号与首尾空白
     */
    private static List<String> cleanUrls(List<String> urls) {
        if (CollUtil.isEmpty(urls)) {
            return urls;
        }
        return urls.stream()
                .filter(StrUtil::isNotBlank)
                .map(HuiDingHuoGoodsSnapshotConverter::cleanUrl)
                .toList();
    }

    /**
     * 清理单个地址
     */
    private static String cleanUrl(String url) {
        return url == null ? null : url.replace("`", "").trim();
    }

    /**
     * 元转分金额
     */
    private static Money toMoney(BigDecimal amount) {
        if (amount == null) {
            return null;
        }
        return Money.of(NumberUtil.mul(amount, BigDecimal.valueOf(100)).intValue());
    }
}
