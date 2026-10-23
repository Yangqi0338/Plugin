package com.newzkl.platform.plugin.hdh;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.goods.domain.service.ThirdPartyGoodsDomain;
import com.newzkl.platform.base.biz.goods.domain.spi.ThirdPartyGoodsStrategy;
import com.newzkl.platform.base.common.ddd.facade.ThirdPartyGoodsResult;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum;
import com.newzkl.platform.plugin.hdh.model.Item;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 惠订货第三方商品同步策略实现
 *
 * <p>会订货平台 push 商品数据(Item) 本策略反序列化 + 状态回写 + 落库记录。
 * 对齐 new-scm 权威语义 {@code SpuFacadeImpl.hdhEvent} (SpuFacadeImpl.java:311-352):
 * 按 outSpuId 查本系统 SPU → 状态映射 → 回写 spu.state/out_state。
 * 映射: shelfStatus 0(下架)→outState 1(已下架); 1(上架)→outState 0(已上架);
 * 平台 state 恒置 PLATFORM_DOWN。字段映射证据见
 * docs/planning/99-openapi-thirdparty/notes-02-mapping.md。
 * 名称/价格/库存全量重同步不在本策略范围 (NEEDS-HUMAN-DECISION)</p>
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HuiDingHuoGoodsStrategy implements ThirdPartyGoodsStrategy {

    private final ThirdPartyGoodsDomain thirdPartyGoodsDomain;

    @Override
    public ThirdPartyGoodsResult sync(ThirdPartyOrderEnum.PlatformTypeEnum platformType, String outSpuId, String itemJson) {
        // 反序列化会订货商品数据
        Item item = JSONUtil.toBean(itemJson, Item.class);
        if (item == null || item.getId() == null) {
            log.warn("会订货商品同步报文非法 outSpuId={}", outSpuId);
            return new HuiDingHuoGoodsResultAdapter(outSpuId, itemJson, goodsRes(false, null, null, "item payload invalid"));
        }
        log.info("会订货商品同步 outSpuId={} name={} shelfStatus={}",
                item.getId(), item.getName(), item.getShelfStatus());

        // 状态映射 (new-scm SpuFacadeImpl.java:341-348): shelfStatus 0下架→outState 1已下架; 其余→0已上架
        Integer outState = item.getShelfStatus() != null && item.getShelfStatus() == 0 ? 1 : 0;
        Long spuId = thirdPartyGoodsDomain.syncSpuOutState(item.getId(), outState);
        if (spuId == null) {
            // 查无 SPU: 落同步记录 + 返回失败原因, 不抛异常栈
            log.warn("会订货商品同步查无 SPU outSpuId={}", item.getId());
            return new HuiDingHuoGoodsResultAdapter(item.getId(), itemJson,
                    goodsRes(false, null, outState, "spu not found by outSpuId"));
        }
        return new HuiDingHuoGoodsResultAdapter(item.getId(), itemJson, goodsRes(true, spuId, outState, null));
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
    private String goodsRes(boolean synced, Long spuId, Integer outState, String reason) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("synced", synced);
        if (spuId != null) {
            res.put("spuId", spuId);
            res.put("state", "PLATFORM_DOWN");
        }
        if (outState != null) {
            res.put("outState", outState);
        }
        if (reason != null) {
            res.put("reason", reason);
        }
        return JSONUtil.toJsonStr(res);
    }
}
