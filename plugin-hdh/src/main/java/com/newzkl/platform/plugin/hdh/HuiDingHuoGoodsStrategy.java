package com.newzkl.platform.plugin.hdh;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.domain.service.ThirdPartyGoodsDomain;
import com.newzkl.platform.base.biz.goods.domain.spi.ThirdPartyGoodsStrategy;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.biz.vo.CategoryLayerVO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty.ThirdPartyGoodsSnapshotDTO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletAreaAddress;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletBrand;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletCategory;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletCategoryQuery;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletChannelType;
import com.newzkl.platform.base.biz.goods.model.pallet.PalletSpuQuery;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.ThirdPartyGoodsResult;
import com.newzkl.platform.base.common.ddd.model.enums.goods.PalletGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum;
import com.newzkl.platform.plugin.hdh.model.Item;
import com.newzkl.platform.plugin.hdh.model.req.HuiDingHuoAreaAddressListReq;
import com.newzkl.platform.plugin.hdh.model.req.HuiDingHuoGetBrandListReq;
import com.newzkl.platform.plugin.hdh.model.req.HuiDingHuoGetBrandsReq;
import com.newzkl.platform.plugin.hdh.model.req.HuiDingHuoGetCategoryListReq;
import com.newzkl.platform.plugin.hdh.model.req.HuiDingHuoGetChannelTypeListReq;
import com.newzkl.platform.plugin.hdh.model.req.HuiDingHuoProductGetReq;
import com.newzkl.platform.plugin.hdh.model.res.HuiDingHuoAreaAddressListRes;
import com.newzkl.platform.plugin.hdh.model.res.HuiDingHuoGetBrandListRes;
import com.newzkl.platform.plugin.hdh.model.res.HuiDingHuoGetBrandsRes;
import com.newzkl.platform.plugin.hdh.model.res.HuiDingHuoGetCategoryListRes;
import com.newzkl.platform.plugin.hdh.model.res.HuiDingHuoGetChannelTypeListRes;
import com.newzkl.platform.plugin.hdh.model.res.HuiDingHuoProductDetailRes;
import com.newzkl.platform.plugin.hdh.utils.HuiDingHuoGoodsSnapshotConverter;
import com.newzkl.platform.plugin.hdh.utils.HuiDingHuoGoodsUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 会订货商品查询与回调同步策略
 *
 * <p>按外部商品 ID 回写状态，回调包含 SKU 且商品未删除时同步商品快照</p>
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HuiDingHuoGoodsStrategy implements ThirdPartyGoodsStrategy {

    private final ThirdPartyGoodsDomain thirdPartyGoodsDomain;

    private final SpuDomain spuDomain;

    private final PalletGoodsService palletGoodsService;

    @Override
    public Page<SpuVO> palletSpuPage(PalletSpuQuery query) {
        return palletGoodsService.palletSpuPage(query);
    }

    @Override
    public SpuVO palletSpu(PalletSpuQuery query) {
        return palletGoodsService.palletSpuDetail(query);
    }

    @Override
    public List<CategoryLayerVO> palletCategoryList(PalletCategoryQuery query) {
        return palletGoodsService.palletCategoryList(query);
    }

    @Override
    public ThirdPartyGoodsSnapshotDTO getProductById(String productId) {
        try {
            HuiDingHuoProductGetReq request = new HuiDingHuoProductGetReq();
            request.setIds(CollUtil.newArrayList(productId));
            HuiDingHuoProductDetailRes response = HuiDingHuoGoodsUtils.getProductById(request);

            if (response == null || CollUtil.isEmpty(response.getData())) {
                return null;
            }

            Item item = JSONUtil.toBean(JSONUtil.toJsonStr(CollUtil.getFirst(response.getData())), Item.class);
            return HuiDingHuoGoodsSnapshotConverter.toSnapshot(item);
        } catch (Exception e) {
            log.error("获取商品信息失败，productId={}", productId, e);
            return null;
        }
    }

    @Override
    public List<PalletCategory> getCategoryList() {
        try {
            HuiDingHuoGetCategoryListReq request = new HuiDingHuoGetCategoryListReq();
            HuiDingHuoGetCategoryListRes response = HuiDingHuoGoodsUtils.getCategoryList(request);

            if (response == null || response.getData() == null) {
                return new ArrayList<>();
            }

            return TransferUtils.transfers(response.getData(), PalletCategory.class);
        } catch (Exception e) {
            log.error("获取类目列表失败", e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<PalletBrand> getBrandList(int page, int limit) {
        try {
            HuiDingHuoGetBrandListReq request = new HuiDingHuoGetBrandListReq();
            request.setPage(page);
            request.setLimit(limit);
            HuiDingHuoGetBrandListRes response = HuiDingHuoGoodsUtils.getBrandList(request);

            if (response == null || response.getData() == null) {
                return new ArrayList<>();
            }

            return TransferUtils.transfers(response.getData().getDataList(), PalletBrand.class);
        } catch (Exception e) {
            log.error("获取品牌列表失败，page={}, limit={}", page, limit, e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<PalletBrand> getBrands(List<String> brandIds) {
        try {
            HuiDingHuoGetBrandsReq request = new HuiDingHuoGetBrandsReq();
            request.setIds(brandIds);
            HuiDingHuoGetBrandsRes response = HuiDingHuoGoodsUtils.getBrands(request);

            if (response == null || response.getData() == null) {
                return new ArrayList<>();
            }

            return TransferUtils.transfers(response.getData(), PalletBrand.class);
        } catch (Exception e) {
            log.error("获取品牌信息失败，brandIds={}", brandIds, e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<PalletChannelType> getChannelTypeList() {
        try {
            HuiDingHuoGetChannelTypeListReq request = new HuiDingHuoGetChannelTypeListReq();
            HuiDingHuoGetChannelTypeListRes response = HuiDingHuoGoodsUtils.getChannelTypeList(request);

            if (response == null || response.getData() == null) {
                return new ArrayList<>();
            }

            return TransferUtils.transfers(response.getData(), PalletChannelType.class);
        } catch (Exception e) {
            log.error("获取渠道类型列表失败", e);
            return new ArrayList<>();
        }
    }

    @Override
    public List<PalletAreaAddress> getAreaAddressList() {
        try {
            HuiDingHuoAreaAddressListReq request = new HuiDingHuoAreaAddressListReq();
            HuiDingHuoAreaAddressListRes response = HuiDingHuoGoodsUtils.getAreaAddressList(request);

            if (response == null || response.getData() == null) {
                return new ArrayList<>();
            }

            return TransferUtils.transfers(response.getData().getAddressList(), PalletAreaAddress.class);
        } catch (Exception e) {
            log.error("获取地区列表失败", e);
            return new ArrayList<>();
        }
    }

    @Override
    public ThirdPartyGoodsResult sync(ThirdPartyOrderEnum.PlatformTypeEnum platformType, String outSpuId, String itemJson) {
        // 反序列化会订货商品数据
        Item item = JSONUtil.toBean(itemJson, Item.class);
        if (item == null || item.getId() == null) {
            log.warn("会订货商品同步报文非法 outSpuId={}", outSpuId);
            return new HuiDingHuoGoodsResultAdapter(outSpuId, itemJson,
                    goodsRes(false, null, null, "item payload invalid", false, "item payload invalid"));
        }
        log.info("会订货商品同步 outSpuId={} name={} shelfStatus={}",
                item.getId(), item.getName(), item.getShelfStatus());

        PalletGoodsEnum.OutState outState = PalletGoodsEnum.OutState.getByCode(item.getShelfStatus());
        Long spuId = thirdPartyGoodsDomain.syncSpuOutState(item.getId(), outState,
                ThirdPartyOrderEnum.PlatformTypeEnum.HUI_DING_HUO);
        if (spuId == null) {
            // 查无 SPU: 落同步记录 + 返回失败原因, 不抛异常栈
            log.warn("会订货商品同步查无 SPU outSpuId={}", item.getId());
            return new HuiDingHuoGoodsResultAdapter(item.getId(), itemJson,
                    goodsRes(false, null, outState, "spu not found by outSpuId", false, "spu not found"));
        }
        boolean dataSynced = false;
        String dataReason = null;
        if (shouldSyncGoodsData(item)) {
            try {
                ThirdPartyGoodsSnapshotDTO snapshot = HuiDingHuoGoodsSnapshotConverter.toSnapshot(item);
                spuDomain.syncThirdPartyGoods(snapshot);
                dataSynced = true;
            } catch (Exception e) {
                dataReason = e.getMessage();
                log.error("会订货商品数据同步失败 outSpuId={}", item.getId(), e);
            }
        } else {
            dataReason = "sku list empty or goods deleted";
        }
        return new HuiDingHuoGoodsResultAdapter(item.getId(), itemJson,
                goodsRes(true, spuId, outState, null, dataSynced, dataReason));
    }

    @Override
    public boolean supports(Object type) {
        return ThirdPartyOrderEnum.PlatformTypeEnum.HUI_DING_HUO == type;
    }

    /**
     * 组装同步响应 JSON (落 ThirdPartyGoodsRecordDO.responseJson)
     *
     * @param synced   是否完成回写
     * @param spuId    命中的 SPU 主键 可空
     * @param outState 回写的外部商品状态 可空
     * @param reason   失败原因 可空
     * @return 响应 JSON 文本
     */
    private String goodsRes(boolean synced, Long spuId, PalletGoodsEnum.OutState outState, String reason,
                            boolean dataSynced, String dataReason) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("synced", synced);
        res.put("dataSynced", dataSynced);
        if (spuId != null) {
            res.put("spuId", spuId);
            res.put("state", "PLATFORM_DOWN");
        }
        if (outState != null) {
            res.put("outState", outState.getCode());
        }
        if (reason != null) {
            res.put("reason", reason);
        }
        if (dataReason != null) {
            res.put("dataReason", dataReason);
        }
        return JSONUtil.toJsonStr(res);
    }

    /**
     * 判断当前回调是否携带可同步的商品数据
     *
     * @param item 会订货商品
     * @return SKU 非空且商品未删除时返回 true
     */
    private boolean shouldSyncGoodsData(Item item) {
        return (item.getIsDelete() == null || item.getIsDelete() != 1)
                && item.getSkuList() != null && !item.getSkuList().isEmpty();
    }
}
