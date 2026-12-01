package com.newzkl.platform.plugin.activity.domain.service.impl;

import com.newzkl.platform.base.biz.market.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.GoodsApi;
import com.newzkl.platform.plugin.activity.domain.adapt.repository.CciActivityGoodsRepository;
import com.newzkl.platform.plugin.activity.domain.adapt.repository.CciActivityRepository;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityDTO;
import com.newzkl.platform.plugin.activity.model.dto.CciActivityGoodsDTO;
import com.newzkl.platform.plugin.activity.model.req.CciActivitySaveReq;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code CciActivityDomainImpl} 活动商品唯一性校验测试
 *
 * <p>锁定口径: 一个商品同一时间只能参与一个分销活动; 冲突 = 其他活动 state 有效行且归属活动
 * 未开始/进行中/已暂停, 已结束/已作废活动释放商品; 编辑排除当前活动自身; 冲突文案带编码与名称</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CCI 活动商品唯一性校验")
class CciActivityGoodsConflictValidateTest {

    private static final Long NEW_ACTIVITY_ID = 1L;
    private static final Long OTHER_ACTIVITY_ID = 2L;
    private static final Long SPU_A = 101L;
    private static final Long SPU_B = 102L;

    @Mock
    private CciActivityRepository cciActivityRepository;
    @Mock
    private CciActivityGoodsRepository cciActivityGoodsRepository;
    @Mock
    private GoodsApi goodsApi;
    @Mock
    private DictApi dictApi;

    private CciActivityDomainImpl domain;

    @BeforeEach
    void setUp() {
        domain = new CciActivityDomainImpl(cciActivityRepository, cciActivityGoodsRepository, goodsApi, dictApi);
    }

    @Test
    @DisplayName("无冲突: 商品正常落库, 行带活动ID/SPU/有效状态")
    void saveGoodsWithoutConflictShouldBatchCreate() {
        mockCreateAndSpus(spu(SPU_A, "C001", "商品A"));
        mockNoConflict();

        Long id = domain.create(buildReq(goodsItem(SPU_A, 10L)));

        assertEquals(NEW_ACTIVITY_ID, id);
        ArgumentCaptor<List<CciActivityGoodsDTO>> captor = ArgumentCaptor.forClass(List.class);
        verify(cciActivityGoodsRepository).batchCreate(captor.capture());
        CciActivityGoodsDTO row = captor.getValue().getFirst();
        assertEquals(NEW_ACTIVITY_ID, row.getActivityId());
        assertEquals(SPU_A, row.getSpuId());
        assertEquals(CommonEnum.YesOrNo.YES, row.getState());
    }

    @Test
    @DisplayName("商品已在进行中活动: 拒绝保存, 文案带编码与名称, 不落库")
    void saveGoodsWithRunningActivityConflictShouldReject() {
        mockCreateAndSpus(spu(SPU_A, "C001", "商品A"));
        when(cciActivityGoodsRepository.listValidBySpuIdsExcludeActivity(anyList(), eq(NEW_ACTIVITY_ID)))
                .thenReturn(List.of(conflictRow(OTHER_ACTIVITY_ID, SPU_A)));
        when(cciActivityRepository.listByIds(List.of(OTHER_ACTIVITY_ID)))
                .thenReturn(List.of(activity(OTHER_ACTIVITY_ID, CciActivityEnum.State.RUNNING)));

        BusinessException ex = assertThrows(BusinessException.class, () -> domain.create(buildReq(goodsItem(SPU_A, 10L))));

        assertTrue(ex.getMessage().contains("[C001]"), "文案应含商品编码: " + ex.getMessage());
        assertTrue(ex.getMessage().contains("商品A"), "文案应含商品名称: " + ex.getMessage());
        verify(cciActivityGoodsRepository, never()).batchCreate(anyList());
    }

    @Test
    @DisplayName("编辑排除自身活动: 冲突行属当前活动不拦截")
    void updateShouldExcludeSelfActivity() {
        mockSpus(spu(SPU_A, "C001", "商品A"));
        when(cciActivityRepository.detail(NEW_ACTIVITY_ID)).thenReturn(activity(NEW_ACTIVITY_ID, CciActivityEnum.State.RUNNING));
        when(cciActivityRepository.update(any(CciActivityDTO.class))).thenReturn(1);
        when(cciActivityGoodsRepository.listValidBySpuIdsExcludeActivity(anyList(), eq(NEW_ACTIVITY_ID)))
                .thenReturn(List.of(conflictRow(NEW_ACTIVITY_ID, SPU_A)));

        CciActivitySaveReq req = buildReq(goodsItem(SPU_A, 10L));
        req.setId(NEW_ACTIVITY_ID);
        domain.update(req);

        verify(cciActivityGoodsRepository).batchCreate(anyList());
    }

    @Test
    @DisplayName("冲突行归属已结束活动: 释放商品, 不拦截")
    void conflictInEndedActivityShouldPass() {
        mockCreateAndSpus(spu(SPU_A, "C001", "商品A"));
        when(cciActivityGoodsRepository.listValidBySpuIdsExcludeActivity(anyList(), eq(NEW_ACTIVITY_ID)))
                .thenReturn(List.of(conflictRow(OTHER_ACTIVITY_ID, SPU_A)));
        when(cciActivityRepository.listByIds(List.of(OTHER_ACTIVITY_ID)))
                .thenReturn(List.of(activity(OTHER_ACTIVITY_ID, CciActivityEnum.State.ENDED)));

        domain.create(buildReq(goodsItem(SPU_A, 10L)));

        verify(cciActivityGoodsRepository).batchCreate(anyList());
    }

    @Test
    @DisplayName("多个商品冲突: 文案逐个带编码与名称")
    void multipleConflictsShouldListAllWithCodeAndName() {
        mockCreateAndSpus(spu(SPU_A, "C001", "商品A"), spu(SPU_B, "C002", "商品B"));
        when(cciActivityGoodsRepository.listValidBySpuIdsExcludeActivity(anyList(), eq(NEW_ACTIVITY_ID)))
                .thenReturn(List.of(
                        conflictRow(OTHER_ACTIVITY_ID, SPU_A),
                        conflictRow(OTHER_ACTIVITY_ID, SPU_B)));
        when(cciActivityRepository.listByIds(List.of(OTHER_ACTIVITY_ID)))
                .thenReturn(List.of(activity(OTHER_ACTIVITY_ID, CciActivityEnum.State.RUNNING)));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> domain.create(buildReq(goodsItem(SPU_A, 10L), goodsItem(SPU_B, 20L))));

        assertTrue(ex.getMessage().contains("[C001]商品A"), "文案应含商品A: " + ex.getMessage());
        assertTrue(ex.getMessage().contains("[C002]商品B"), "文案应含商品B: " + ex.getMessage());
        verify(cciActivityGoodsRepository, never()).batchCreate(anyList());
    }

    @Test
    @DisplayName("冲突行归属已作废活动: 释放商品, 不拦截")
    void conflictInInvalidActivityShouldPass() {
        mockCreateAndSpus(spu(SPU_A, "C001", "商品A"));
        when(cciActivityGoodsRepository.listValidBySpuIdsExcludeActivity(anyList(), eq(NEW_ACTIVITY_ID)))
                .thenReturn(List.of(conflictRow(OTHER_ACTIVITY_ID, SPU_A)));
        when(cciActivityRepository.listByIds(List.of(OTHER_ACTIVITY_ID)))
                .thenReturn(List.of(activity(OTHER_ACTIVITY_ID, CciActivityEnum.State.INVALID)));

        domain.create(buildReq(goodsItem(SPU_A, 10L)));

        verify(cciActivityGoodsRepository).batchCreate(anyList());
    }

    /**
     * 打桩活动主档创建 (返回新活动ID) 与 SPU 批量查询
     *
     * @param spus goodsApi 返回的 SPU 列表
     */
    private void mockCreateAndSpus(ApiSpuVO... spus) {
        when(cciActivityRepository.create(any(CciActivityDTO.class))).thenReturn(NEW_ACTIVITY_ID);
        when(goodsApi.spuListByIds(anyList())).thenReturn(List.of(spus));
    }

    /**
     * 打桩 SPU 批量查询 (update 路径不建活动, 不 stub create)
     *
     * @param spus goodsApi 返回的 SPU 列表
     */
    private void mockSpus(ApiSpuVO... spus) {
        when(goodsApi.spuListByIds(anyList())).thenReturn(List.of(spus));
    }

    private void mockNoConflict() {
        when(cciActivityGoodsRepository.listValidBySpuIdsExcludeActivity(anyList(), any()))
                .thenReturn(List.of());
    }

    private CciActivitySaveReq buildReq(CciActivitySaveReq.GoodsItem... goods) {
        CciActivitySaveReq req = new CciActivitySaveReq();
        req.setType(CciActivityEnum.Type.DISTRIBUTION);
        req.setName("测试活动");
        req.setAwards(List.of(award(0), award(1), award(2), award(3), award(4)));
        req.setGoods(List.of(goods));
        return req;
    }

    private CciActivitySaveReq.AwardItem award(int generation) {
        CciActivitySaveReq.AwardItem award = new CciActivitySaveReq.AwardItem();
        award.setGeneration(generation);
        award.setCommissionRate(new BigDecimal("0.10"));
        return award;
    }

    private CciActivitySaveReq.GoodsItem goodsItem(Long spuId, Long channelId) {
        CciActivitySaveReq.GoodsItem item = new CciActivitySaveReq.GoodsItem();
        item.setSpuId(spuId);
        item.setChannelId(channelId);
        return item;
    }

    private ApiSpuVO spu(Long id, String code, String name) {
        ApiSpuVO vo = new ApiSpuVO();
        vo.setId(id);
        vo.setCode(code);
        vo.setName(name);
        return vo;
    }

    private CciActivityGoodsDTO conflictRow(Long activityId, Long spuId) {
        CciActivityGoodsDTO row = new CciActivityGoodsDTO();
        row.setActivityId(activityId);
        row.setSpuId(spuId);
        return row;
    }

    private CciActivityDTO activity(Long id, CciActivityEnum.State state) {
        CciActivityDTO dto = new CciActivityDTO();
        dto.setId(id);
        dto.setState(state);
        return dto;
    }
}
