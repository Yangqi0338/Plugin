package com.newzkl.platform.plugin.appmarket.action.task;

import com.newzkl.platform.plugin.appmarket.domain.service.AppMarketDividendDomain;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * 月度分红账单任务测试
 *
 * <p>覆盖默认月份遍历三个类型与单类型失败隔离</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("月度分红账单任务")
class AppMarketDividendBillTaskTest {

    @Mock
    private AppMarketDividendDomain appMarketDividendDomain;

    @InjectMocks
    private AppMarketDividendBillTask appMarketDividendBillTask;

    @Test
    @DisplayName("默认生成上月: 遍历三个应用类型")
    void generate_defaultMonth_generatesAllTypes() {
        String lastMonth = YearMonth.now().minusMonths(1).toString();

        appMarketDividendBillTask.generate();

        verify(appMarketDividendDomain, times(3)).generate(any(), any());
        for (AppMarketEnum.AppType appType : AppMarketEnum.AppType.values()) {
            verify(appMarketDividendDomain).generate(appType, lastMonth);
        }
    }

    @Test
    @DisplayName("单类型失败不阻塞其他类型")
    void generate_typeFailure_isolatesFailure() {
        doThrow(new IllegalStateException("配置异常")).when(appMarketDividendDomain)
                .generate(AppMarketEnum.AppType.PARTNER_ORDER, YearMonth.now().minusMonths(1).toString());

        assertDoesNotThrow(() -> appMarketDividendBillTask.generate());

        for (AppMarketEnum.AppType appType : AppMarketEnum.AppType.values()) {
            verify(appMarketDividendDomain).generate(appType, YearMonth.now().minusMonths(1).toString());
        }
    }
}
