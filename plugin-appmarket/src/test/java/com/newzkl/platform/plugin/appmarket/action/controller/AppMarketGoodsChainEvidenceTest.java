package com.newzkl.platform.plugin.appmarket.action.controller;

import com.newzkl.platform.base.common.ddd.action.evidence.ChainEvidenceView;
import com.newzkl.platform.base.common.ddd.model.annotation.ChainBizNoField;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketGoodsSelectQuery;
import com.newzkl.platform.plugin.appmarket.model.req.AppMarketGoodsCardListReq;
import com.newzkl.platform.plugin.appmarket.model.res.AppMarketGoodsCardRes;
import com.newzkl.platform.plugin.appmarket.model.res.AppMarketGoodsSelectRes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 应用市场商品接口知链存证接入测试
 *
 * <p>锁定: 选品与商品卡接口均由存证出参切面增强; 出参行按 spuId 取商品审核存证 (SUPPLIER 口径);
 * goodsId 为铺货行主键, 不作为取号字段</p>
 *
 * @author noah
 */
@DisplayName("应用市场商品接口知链存证")
class AppMarketGoodsChainEvidenceTest {

    @Test
    @DisplayName("选品接口标注存证出参增强")
    void selectIsMarkedForChainEvidence() throws NoSuchMethodException {
        assertNotNull(AppMarketGoodsController.class
                .getMethod("select", AppMarketGoodsSelectQuery.class)
                .getAnnotation(ChainEvidenceView.class));
    }

    @Test
    @DisplayName("商品卡接口标注存证出参增强")
    void listByIdsIsMarkedForChainEvidence() throws NoSuchMethodException {
        assertNotNull(AppMarketGoodsController.class
                .getMethod("listByIds", AppMarketGoodsCardListReq.class)
                .getAnnotation(ChainEvidenceView.class));
    }

    @Test
    @DisplayName("选品行按 spuId 取商品审核存证")
    void selectRowUsesSpuIdForGoodsAuditEvidence() {
        assertGoodsAuditEvidence(AppMarketGoodsSelectRes.class);
    }

    @Test
    @DisplayName("商品卡行按 spuId 取商品审核存证")
    void cardRowUsesSpuIdForGoodsAuditEvidence() {
        assertGoodsAuditEvidence(AppMarketGoodsCardRes.class);
    }

    private static void assertGoodsAuditEvidence(Class<?> type) {
        Field spuId = field(type, "spuId");
        assertNotNull(spuId, () -> type.getSimpleName() + ".spuId 字段缺失");
        ChainBizNoField annotation = spuId.getAnnotation(ChainBizNoField.class);
        assertNotNull(annotation, () -> type.getSimpleName() + ".spuId 缺少存证取号注解");
        assertEquals(BlockchainEnum.BizType.GOODS_AUDIT, annotation.bizType());
        assertEquals(PurseEnum.User.SUPPLIER, annotation.accountType());
        assertNull(field(type, "goodsId").getAnnotation(ChainBizNoField.class),
                () -> type.getSimpleName() + ".goodsId 为铺货行主键, 不应作为存证取号字段");
    }

    private static Field field(Class<?> type, String name) {
        return Arrays.stream(type.getDeclaredFields())
                .filter(field -> field.getName().equals(name))
                .findFirst()
                .orElse(null);
    }
}
