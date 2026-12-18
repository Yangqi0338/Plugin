package com.newzkl.platform.plugin.wxapp.action.controller;

import com.newzkl.platform.base.biz.store.model.query.DistributionRandomQuery;
import com.newzkl.platform.base.common.ddd.action.evidence.ChainEvidenceView;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class WxappStoreGoodsChainEvidenceTest {

    @Test
    void anonymousDistributionDetailIsMarkedForChainEvidence() throws NoSuchMethodException {
        assertNotNull(WxappStoreGoodsController.class
                .getMethod("getDistributionGoodsDetail", Long.class, Long.class, Long.class)
                .getAnnotation(ChainEvidenceView.class));
    }

    @Test
    void anonymousRandomDistributionListIsMarkedForChainEvidence() throws NoSuchMethodException {
        assertNotNull(WxappStoreGoodsController.class
                .getMethod("randomSelectedGoodsList", DistributionRandomQuery.class)
                .getAnnotation(ChainEvidenceView.class));
    }
}
