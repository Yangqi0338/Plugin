package com.newzkl.platform.plugin.appmarket.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.newzkl.platform.plugin.appmarket.action.cmd.AppMarketDividendSettleCommand;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketDividendDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketDividendBillDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketDividendUserBillDTO;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketDividendBillQuery;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketDividendUserBillQuery;
import com.newzkl.platform.plugin.appmarket.model.res.AppMarketDividendUserBillRes;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 分红账单控制器测试
 *
 * <p>覆盖查询与操作委派、命令参数校验</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("分红账单控制器")
class AppMarketDividendControllerTest {

    private static Validator validator;

    private static final ObjectMapper METADATA_MAPPER = new ObjectMapper().registerModule(new JavaTimeModule());

    @Mock
    private AppMarketDividendDomain appMarketDividendDomain;

    @InjectMocks
    private AppMarketDividendController appMarketDividendController;

    @BeforeAll
    static void initValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    @DisplayName("账单分页委派领域查询")
    void page_delegates() {
        Page<AppMarketDividendBillDTO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(new AppMarketDividendBillDTO()));
        when(appMarketDividendDomain.pageBills(any())).thenReturn(page);

        assertEquals(1, appMarketDividendController.page(new AppMarketDividendBillQuery())
                .getData().getRecords().size());
    }

    @Test
    @DisplayName("人员明细分页委派领域查询")
    void userPage_delegates() {
        AppMarketDividendUserBillQuery query = new AppMarketDividendUserBillQuery();
        query.setBillId(10L);
        Page<AppMarketDividendUserBillRes> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(new AppMarketDividendUserBillRes()));
        when(appMarketDividendDomain.pageUsers(query)).thenReturn(page);

        assertEquals(1, appMarketDividendController.userPage(query).getData().getRecords().size());
    }

    @Test
    @DisplayName("账单分页返回操作元信息")
    void page_returnsOperatorMetadata() {
        Page<AppMarketDividendBillDTO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(TransferUtils.transfer(metadataValues(), AppMarketDividendBillDTO::new)));
        when(appMarketDividendDomain.pageBills(any())).thenReturn(page);

        JsonNode node = METADATA_MAPPER.valueToTree(appMarketDividendController.page(new AppMarketDividendBillQuery())
                .getData().getRecords().get(0));
        assertMetadata(node);
    }

    @Test
    @DisplayName("人员明细分页返回操作元信息")
    void userPage_returnsOperatorMetadata() {
        AppMarketDividendUserBillQuery query = new AppMarketDividendUserBillQuery();
        query.setBillId(10L);
        Page<AppMarketDividendUserBillRes> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(TransferUtils.transfer(metadataValues(), AppMarketDividendUserBillRes::new)));
        when(appMarketDividendDomain.pageUsers(query)).thenReturn(page);

        JsonNode node = METADATA_MAPPER.valueToTree(appMarketDividendController.userPage(query)
                .getData().getRecords().get(0));
        assertMetadata(node);
    }

    private void assertMetadata(JsonNode node) {
        assertEquals(100L, node.path("creatorId").asLong());
        assertFalse(node.path("createTime").isMissingNode());
        assertFalse(node.path("updateTime").isMissingNode());
        assertEquals("张三", node.path("creatorName").asText());
        assertEquals(200L, node.path("updater").asLong());
        assertEquals("李四", node.path("updaterName").asText());
        assertFalse(node.has("executor"));
    }

    private Map<String, Object> metadataValues() {
        ExecutorDTO executor = new ExecutorDTO();
        executor.setCreatorName("张三");
        executor.setUpdater(200L);
        executor.setUpdaterName("李四");
        Map<String, Object> values = new HashMap<>();
        values.put("billId", 10L);
        values.put("creatorId", 100L);
        values.put("createTime", LocalDateTime.of(2026, 12, 1, 0, 0));
        values.put("updateTime", LocalDateTime.of(2026, 12, 2, 0, 0));
        values.put("executor", executor);
        return values;
    }

    @Test
    @DisplayName("结算携带调整营收委派领域")
    void settle_delegatesWithAdjustedRevenue() {
        AppMarketDividendSettleCommand command = new AppMarketDividendSettleCommand();
        command.setBillId(10L);
        command.setAdjustedRevenue(Money.of("10000"));

        appMarketDividendController.settle(command);

        verify(appMarketDividendDomain).settle(10L, command.getAdjustedRevenue());
    }

    @Test
    @DisplayName("结算不带调整营收: 调整营收可为空")
    void settleCommand_optionalAdjustedRevenue_valid() {
        AppMarketDividendSettleCommand command = new AppMarketDividendSettleCommand();
        command.setBillId(10L);

        appMarketDividendController.settle(command);

        verify(appMarketDividendDomain).settle(10L, null);
        assertTrue(validator.validate(command).isEmpty());
    }

    @Test
    @DisplayName("结算命令缺少账单ID: 校验失败")
    void settleCommand_missingBillId_invalid() {
        assertTrue(validator.validate(new AppMarketDividendSettleCommand()).iterator().hasNext());
    }

    @Test
    @DisplayName("人员明细查询缺少账单ID: 校验失败")
    void userBillQuery_missingBillId_invalid() {
        assertFalse(validator.validate(new AppMarketDividendUserBillQuery()).isEmpty());
    }
}
