package com.newzkl.platform.plugin.bi.application.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.facade.model.MaterialBusinessItemRpcVO;
import com.newzkl.platform.base.biz.content.facade.model.MaterialBusinessPageRpcQuery;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import com.newzkl.platform.plugin.bi.domain.adapt.api.VideoMaterialBusinessApi;
import com.newzkl.platform.plugin.bi.domain.service.VideoMaterialStatDomain;
import com.newzkl.platform.plugin.bi.model.dto.VideoMaterialStatInfo;
import com.newzkl.platform.plugin.bi.model.req.supplier.SupplierVideoMaterialPageReq;
import com.newzkl.platform.plugin.bi.model.res.supplier.SupplierVideoMaterialItemRes;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SupplierVideoMaterialServiceImplTest {

    @Test
    void pageKeepsBusinessRecordsAndFillsMissingStatsWithZero() {
        VideoMaterialStatDomain statDomain = mock(VideoMaterialStatDomain.class);
        VideoMaterialBusinessApi businessApi = mock(VideoMaterialBusinessApi.class);
        SupplierVideoMaterialServiceImpl service = new SupplierVideoMaterialServiceImpl(statDomain, businessApi);
        MaterialBusinessItemRpcVO first = new MaterialBusinessItemRpcVO();
        first.setId(11L);
        first.setMaterialNo("M-11");
        first.setDescription("第一条");
        MaterialBusinessItemRpcVO second = new MaterialBusinessItemRpcVO();
        second.setId(12L);
        second.setMaterialNo("M-12");
        when(businessApi.businessPage(any())).thenReturn(new Page<MaterialBusinessItemRpcVO>(3, 2, 9)
                .setRecords(List.of(first, second)));
        VideoMaterialStatInfo stat = new VideoMaterialStatInfo();
        stat.setPlayPv(8L);
        when(statDomain.materialStats(7L, List.of(11L, 12L))).thenReturn(Map.of(11L, stat));
        SupplierVideoMaterialPageReq query = new SupplierVideoMaterialPageReq();
        query.setPageNo(3);
        query.setPageSize(2);
        query.setMaterialNo("M-11");

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(7L);
            Page<SupplierVideoMaterialItemRes> result = service.page(query);

            assertThat(result.getCurrent()).isEqualTo(3);
            assertThat(result.getSize()).isEqualTo(2);
            assertThat(result.getTotal()).isEqualTo(9);
            assertThat(result.getRecords()).extracting(SupplierVideoMaterialItemRes::getId)
                    .containsExactly(11L, 12L);
            assertThat(result.getRecords().getFirst().getDescription()).isEqualTo("第一条");
            assertThat(result.getRecords().getFirst().getStatistics().getPlayPv()).isEqualTo(8L);
            assertThat(result.getRecords().get(1).getStatistics().getPlayPv()).isZero();
        }
        ArgumentCaptor<MaterialBusinessPageRpcQuery> captured =
                ArgumentCaptor.forClass(MaterialBusinessPageRpcQuery.class);
        verify(businessApi).businessPage(captured.capture());
        assertThat(captured.getValue().getSupplierId()).isEqualTo(7L);
        assertThat(captured.getValue().getMediaType()).isEqualTo(MaterialEnum.MediaType.VIDEO);
        assertThat(captured.getValue().getBizType()).isEqualTo(MaterialEnum.BizType.SPU_VIDEO);
        assertThat(captured.getValue().getMaterialNoList()).containsExactly("M-11");
        verify(statDomain).materialStats(eq(7L), eq(List.of(11L, 12L)));
    }
}
