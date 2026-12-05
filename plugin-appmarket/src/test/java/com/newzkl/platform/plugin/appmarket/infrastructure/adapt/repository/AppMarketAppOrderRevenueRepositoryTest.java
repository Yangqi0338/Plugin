package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.repository;

import com.newzkl.platform.plugin.appmarket.infrastructure.dao.AppMarketAppOrderDAO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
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
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 应用订单营收汇总测试
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("应用订单营收汇总")
class AppMarketAppOrderRevenueRepositoryTest {

    @Mock
    private AppMarketAppOrderDAO appMarketAppOrderDAO;

    @InjectMocks
    private AppMarketAppOrderRepositoryImpl appMarketAppOrderRepository;

    @Test
    @DisplayName("窗口内货款合计转换为金额")
    void sumGoodsAmount_returnsSum() {
        when(appMarketAppOrderDAO.selectObjs(any())).thenReturn(List.of(new BigDecimal("12345")));

        var amount = appMarketAppOrderRepository.sumGoodsAmount(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE,
                LocalDateTime.of(2026, 12, 1, 0, 0), LocalDateTime.of(2027, 1, 1, 0, 0));

        assertEquals(Long.valueOf(12345L), amount.getCent());
    }

    @Test
    @DisplayName("窗口内无订单返回零")
    void sumGoodsAmount_emptyReturnsZero() {
        when(appMarketAppOrderDAO.selectObjs(any())).thenReturn(List.of());

        var amount = appMarketAppOrderRepository.sumGoodsAmount(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE,
                LocalDateTime.of(2026, 12, 1, 0, 0), LocalDateTime.of(2027, 1, 1, 0, 0));

        assertEquals(Long.valueOf(0L), amount.getCent());
    }
}
