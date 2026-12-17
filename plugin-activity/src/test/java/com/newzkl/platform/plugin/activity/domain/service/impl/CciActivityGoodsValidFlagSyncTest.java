package com.newzkl.platform.plugin.activity.domain.service.impl;

import com.newzkl.platform.base.biz.market.domain.adapt.api.GoodsApi;
import com.newzkl.platform.plugin.activity.domain.adapt.repository.CciActivityGoodsRepository;
import com.newzkl.platform.plugin.activity.domain.adapt.repository.CciActivityRepository;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * CCI 活动商品失效标记联动测试
 *
 * <p>商品销售状态 → 失效标记映射 (在售恢复, 其余置失效); 活动缓存已移除, 直读 DB</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CCI 活动商品失效标记联动 syncGoodsValidFlag")
class CciActivityGoodsValidFlagSyncTest {

    private static final List<Long> SPU_IDS = List.of(100L, 200L);

    @Mock
    private CciActivityRepository cciActivityRepository;
    @Mock
    private CciActivityGoodsRepository cciActivityGoodsRepository;
    @Mock
    private GoodsApi goodsApi;

    private CciActivityDomainImpl domain;

    @BeforeEach
    void setUp() {
        domain = new CciActivityDomainImpl(cciActivityRepository,
                cciActivityGoodsRepository, goodsApi, code -> null);
    }

    @Test
    @DisplayName("下架事件 (供应商下架) 置失效")
    void downEventMarksInvalid() {
        whenListActivityIds();
        domain.syncGoodsValidFlag(SPU_IDS, SpuEnum.State.DOWN);
        verify(cciActivityGoodsRepository).updateValidFlagBySpuIds(SPU_IDS, CciActivityEnum.GoodsFlag.INVALID);
    }

    @Test
    @DisplayName("仓库中等非在售状态同样置失效")
    void storeStateMarksInvalid() {
        whenListActivityIds();
        domain.syncGoodsValidFlag(SPU_IDS, SpuEnum.State.STORE);
        verify(cciActivityGoodsRepository).updateValidFlagBySpuIds(SPU_IDS, CciActivityEnum.GoodsFlag.INVALID);
    }

    @Test
    @DisplayName("重新上架 (在售) 恢复正常标记")
    void saleEventRestoresNormal() {
        whenListActivityIds();
        domain.syncGoodsValidFlag(SPU_IDS, SpuEnum.State.SALE);
        verify(cciActivityGoodsRepository).updateValidFlagBySpuIds(SPU_IDS, CciActivityEnum.GoodsFlag.NORMAL);
    }

    @Test
    @DisplayName("空 SPU 集或空状态静默返回, 不触仓储")
    void emptyGuardSkips() {
        domain.syncGoodsValidFlag(List.of(), SpuEnum.State.SALE);
        domain.syncGoodsValidFlag(SPU_IDS, null);
        verifyNoInteractions(cciActivityGoodsRepository);
    }

    private void whenListActivityIds() {
        when(cciActivityGoodsRepository.listActivityIdsBySpuIds(SPU_IDS)).thenReturn(List.of(1L, 2L));
    }
}
