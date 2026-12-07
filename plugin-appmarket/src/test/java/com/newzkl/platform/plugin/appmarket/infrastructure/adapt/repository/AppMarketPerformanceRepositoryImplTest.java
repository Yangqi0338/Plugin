package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.newzkl.platform.plugin.appmarket.infrastructure.dao.AppMarketPerformanceRecordDAO;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketPerformanceRecordDO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketPerformanceDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketPerformanceSummaryDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketPerformanceAccountQuery;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketPerformanceSummaryQuery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;

/**
 * 业绩记录仓储测试
 *
 * <p>覆盖明细分页转换、全员汇总分组映射与空结果</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("业绩记录仓储")
class AppMarketPerformanceRepositoryImplTest {

    private static final ObjectMapper METADATA_MAPPER = new ObjectMapper().registerModule(new JavaTimeModule());

    @Mock
    private AppMarketPerformanceRecordDAO appMarketPerformanceRecordDAO;

    @InjectMocks
    private AppMarketPerformanceRepositoryImpl appMarketPerformanceRepository;

    @Test
    @DisplayName("全员汇总: 分组行映射个人/直推/团队业绩")
    void summaryPage_mapsGroupedRows() {
        Map<String, Object> row = new HashMap<>();
        row.put("benefit_account_id", 1001L);
        row.put("personal_amount", new BigDecimal("10000"));
        row.put("direct_amount", new BigDecimal("5000"));
        Page<Map<String, Object>> rawPage = new Page<>(1, 10, 1);
        rawPage.setRecords(List.of(row));
        doReturn(rawPage).when(appMarketPerformanceRecordDAO).selectMapsPage(any(), any());

        Page<AppMarketPerformanceSummaryDTO> result = appMarketPerformanceRepository.summaryPage(summaryQuery());

        assertEquals(1, result.getTotal());
        AppMarketPerformanceSummaryDTO summary = result.getRecords().get(0);
        assertEquals(1001L, summary.getAccountId());
        assertEquals(Long.valueOf(10000L), summary.getPersonalAmount().getCent());
        assertEquals(Long.valueOf(5000L), summary.getDirectAmount().getCent());
        assertEquals(Long.valueOf(15000L), summary.getTeamAmount().getCent());
    }

    @Test
    @DisplayName("全员汇总: 账单生成用全量分组映射")
    void summarize_mapsAllRows() {
        Map<String, Object> row = new HashMap<>();
        row.put("benefit_account_id", 1001L);
        row.put("personal_amount", new BigDecimal("10000"));
        row.put("direct_amount", new BigDecimal("0"));
        doReturn(List.of(row)).when(appMarketPerformanceRecordDAO).selectMaps(any());

        List<AppMarketPerformanceSummaryDTO> summaries = appMarketPerformanceRepository.summarize(
                AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE, "2026-12");

        assertEquals(1, summaries.size());
        assertEquals(Long.valueOf(10000L), summaries.get(0).getTeamAmount().getCent());
    }

    @Test
    @DisplayName("全员汇总: 无业绩返回空分页")
    void summaryPage_empty() {
        Page<Map<String, Object>> rawPage = new Page<>(1, 10, 0);
        rawPage.setRecords(List.of());
        doReturn(rawPage).when(appMarketPerformanceRecordDAO).selectMapsPage(any(), any());

        Page<AppMarketPerformanceSummaryDTO> result = appMarketPerformanceRepository.summaryPage(summaryQuery());

        assertTrue(result.getRecords().isEmpty());
        assertEquals(0, result.getTotal());
    }

    @Test
    @DisplayName("账户明细: 记录转换为明细分页")
    void pageAccount_convertsRows() {
        AppMarketPerformanceRecordDO record = new AppMarketPerformanceRecordDO();
        record.setOrderId(7001L);
        record.setOrderNo("NO7001");
        record.setAppId(300L);
        record.setAppType(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE);
        record.setEventId("7001");
        record.setSource(AppMarketEnum.PerformanceSource.ORDER_PAYMENT);
        record.setPerfType(AppMarketEnum.PerformanceType.PERSONAL);
        record.setBuyerAccountId(1001L);
        record.setBenefitAccountId(1001L);
        record.setAmount(Money.of(10000L));
        record.setPayTime(LocalDateTime.of(2026, 12, 5, 10, 0));
        record.setBillMonth("2026-12");
        Page<AppMarketPerformanceRecordDO> doPage = new Page<>(1, 10, 1);
        doPage.setRecords(List.of(record));
        doReturn(doPage).when(appMarketPerformanceRecordDAO).selectPage(any(), any());

        AppMarketPerformanceAccountQuery query = new AppMarketPerformanceAccountQuery();
        query.setAccountId(1001L);
        Page<AppMarketPerformanceDTO> result = appMarketPerformanceRepository.pageAccount(query);

        assertEquals(1, result.getTotal());
        AppMarketPerformanceDTO dto = result.getRecords().get(0);
        assertEquals(7001L, dto.getOrderId());
        assertEquals(AppMarketEnum.PerformanceType.PERSONAL, dto.getPerfType());
        assertEquals(Long.valueOf(10000L), dto.getAmount().getCent());
    }

    @Test
    @DisplayName("账户明细: 转换时带出操作元信息")
    void pageAccount_carriesOperatorMetadata() {
        AppMarketPerformanceRecordDO record = new AppMarketPerformanceRecordDO();
        record.setOrderId(7001L);
        record.setPayTime(LocalDateTime.of(2026, 12, 5, 10, 0));
        record.setCreatorId(100L);
        record.setCreateTime(LocalDateTime.of(2026, 12, 1, 0, 0));
        record.setUpdateTime(LocalDateTime.of(2026, 12, 2, 0, 0));
        ExecutorDTO executor = new ExecutorDTO();
        executor.setCreatorName("张三");
        executor.setUpdater(200L);
        executor.setUpdaterName("李四");
        record.setExecutor(executor);
        Page<AppMarketPerformanceRecordDO> doPage = new Page<>(1, 10, 1);
        doPage.setRecords(List.of(record));
        doReturn(doPage).when(appMarketPerformanceRecordDAO).selectPage(any(), any());

        AppMarketPerformanceAccountQuery query = new AppMarketPerformanceAccountQuery();
        query.setAccountId(1001L);
        AppMarketPerformanceDTO dto = appMarketPerformanceRepository.pageAccount(query).getRecords().get(0);

        JsonNode node = METADATA_MAPPER.valueToTree(dto);
        assertEquals(100L, node.path("creatorId").asLong());
        assertFalse(node.path("createTime").isMissingNode());
        assertFalse(node.path("updateTime").isMissingNode());
        assertEquals("张三", node.path("creatorName").asText());
        assertEquals(200L, node.path("updater").asLong());
        assertEquals("李四", node.path("updaterName").asText());
        assertFalse(node.has("executor"));
    }

    @Test
    @DisplayName("全员汇总: 响应不包含操作元信息")
    void summaryPage_noOperatorMetadata() {
        Map<String, Object> row = new HashMap<>();
        row.put("benefit_account_id", 1001L);
        row.put("personal_amount", new BigDecimal("10000"));
        row.put("direct_amount", new BigDecimal("5000"));
        Page<Map<String, Object>> rawPage = new Page<>(1, 10, 1);
        rawPage.setRecords(List.of(row));
        doReturn(rawPage).when(appMarketPerformanceRecordDAO).selectMapsPage(any(), any());

        AppMarketPerformanceSummaryDTO summary = appMarketPerformanceRepository.summaryPage(summaryQuery())
                .getRecords().get(0);

        JsonNode node = METADATA_MAPPER.valueToTree(summary);
        assertFalse(node.has("creatorId"));
        assertFalse(node.has("createTime"));
        assertFalse(node.has("updateTime"));
        assertFalse(node.has("creatorName"));
        assertFalse(node.has("updater"));
        assertFalse(node.has("updaterName"));
    }

    private AppMarketPerformanceSummaryQuery summaryQuery() {
        AppMarketPerformanceSummaryQuery query = new AppMarketPerformanceSummaryQuery();
        query.setAppType(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE);
        query.setBillMonth("2026-12");
        return query;
    }
}
