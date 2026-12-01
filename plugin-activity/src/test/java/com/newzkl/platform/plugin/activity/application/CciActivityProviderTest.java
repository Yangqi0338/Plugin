package com.newzkl.platform.plugin.activity.application;

import com.newzkl.platform.base.biz.market.facade.model.CciActivitySnapshotRpcVO;
import com.newzkl.platform.base.biz.market.facade.model.CciOrderCheckRpcQuery;
import com.newzkl.platform.plugin.activity.application.service.CciActivityCheckService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CciActivityProvider 下单校验委托测试
 *
 * <p>快照构建单一权威在 CciActivityCheckService (业务断言见其 Impl 测试), 此处只验 RPC 契约
 * 把 query 字段正确透传</p>
 *
 * @author noah
 */
@DisplayName("CCI 活动下单校验 RPC 委托")
@ExtendWith(MockitoExtension.class)
class CciActivityProviderTest {

    @Mock
    private CciActivityCheckService cciActivityCheckService;

    @InjectMocks
    private CciActivityProvider provider;

    @Test
    @DisplayName("checkAndSnapshot: activityId/goodsIds 原样透传服务, 结果原样返回")
    void checkAndSnapshot_delegatesToService() {
        CciOrderCheckRpcQuery query = new CciOrderCheckRpcQuery();
        query.setActivityId(1L);
        query.setGoodsIds(List.of(200L, 300L));
        CciActivitySnapshotRpcVO vo = new CciActivitySnapshotRpcVO();
        vo.setUsable(true);
        when(cciActivityCheckService.checkAndSnapshot(1L, List.of(200L, 300L))).thenReturn(vo);

        CciActivitySnapshotRpcVO result = provider.checkAndSnapshot(query);

        assertSame(vo, result);
        ArgumentCaptor<Long> activityIdCaptor = ArgumentCaptor.forClass(Long.class);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Long>> goodsCaptor = ArgumentCaptor.forClass(List.class);
        verify(cciActivityCheckService).checkAndSnapshot(activityIdCaptor.capture(), goodsCaptor.capture());
        assertEquals(1L, activityIdCaptor.getValue());
        assertEquals(List.of(200L, 300L), goodsCaptor.getValue());
    }
}
