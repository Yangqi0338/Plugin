package com.newzkl.platform.plugin.appmarket.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.plugin.appmarket.action.cmd.AppMarketDividendAdjustCommand;
import com.newzkl.platform.plugin.appmarket.action.cmd.AppMarketDividendSettleCommand;
import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketDividendDomain;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketDividendBillDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketDividendUserBillDTO;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketDividendBillQuery;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketDividendUserBillQuery;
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

import java.util.List;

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
        Page<AppMarketDividendUserBillDTO> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(new AppMarketDividendUserBillDTO()));
        when(appMarketDividendDomain.pageUsers(query)).thenReturn(page);

        assertEquals(1, appMarketDividendController.userPage(query).getData().getRecords().size());
    }

    @Test
    @DisplayName("调整营收委派领域")
    void adjust_delegates() {
        AppMarketDividendAdjustCommand command = new AppMarketDividendAdjustCommand();
        command.setBillId(10L);
        command.setAdjustedRevenue(Money.of("10000"));

        appMarketDividendController.adjust(command);

        verify(appMarketDividendDomain).adjust(10L, command.getAdjustedRevenue());
    }

    @Test
    @DisplayName("结算委派领域")
    void settle_delegates() {
        AppMarketDividendSettleCommand command = new AppMarketDividendSettleCommand();
        command.setBillId(10L);

        appMarketDividendController.settle(command);

        verify(appMarketDividendDomain).settle(10L);
    }

    @Test
    @DisplayName("调整命令缺少账单ID或营收: 校验失败")
    void adjustCommand_missingFields_invalid() {
        AppMarketDividendAdjustCommand command = new AppMarketDividendAdjustCommand();

        assertFalse(validator.validate(command).isEmpty());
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
