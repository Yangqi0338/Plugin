package com.newzkl.platform.plugin.bi.application.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.material.MaterialDomain;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.biz.content.model.res.MaterialBizRes;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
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
        MaterialDomain materialDomain = mock(MaterialDomain.class);
        SupplierVideoMaterialServiceImpl service = new SupplierVideoMaterialServiceImpl(statDomain, materialDomain);
        MaterialBizRes first = new MaterialBizRes();
        first.setId(11L);
        first.setMaterialNo("M-11");
        first.setDescription("第一条");
        MaterialBizRes second = new MaterialBizRes();
        second.setId(12L);
        second.setMaterialNo("M-12");
        when(materialDomain.businessPage(eq(7L), any())).thenReturn(new Page<MaterialBizRes>(3, 2, 9)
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
        ArgumentCaptor<MaterialQuery> captured = ArgumentCaptor.forClass(MaterialQuery.class);
        verify(materialDomain).businessPage(eq(7L), captured.capture());
        assertThat(captured.getValue().getMediaType()).isEqualTo(MaterialEnum.MediaType.VIDEO);
        assertThat(captured.getValue().getBizType()).isEqualTo(MaterialEnum.BizType.SPU_VIDEO);
        assertThat(captured.getValue().getMaterialNoList()).containsExactly("M-11");
        verify(statDomain).materialStats(eq(7L), eq(List.of(11L, 12L)));
    }
}
