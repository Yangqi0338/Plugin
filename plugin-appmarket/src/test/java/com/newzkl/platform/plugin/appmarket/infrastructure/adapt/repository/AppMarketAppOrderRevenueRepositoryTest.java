package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import com.newzkl.platform.plugin.appmarket.infrastructure.dao.AppMarketAppOrderDAO;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketAppOrderDO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.type.TypeHandler;
import org.junit.jupiter.api.BeforeAll;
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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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

    @BeforeAll
    @SuppressWarnings({"unchecked", "rawtypes"})
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register((Class) Money.class, new MoneyTypeHandler());
        configuration.getTypeHandlerRegistry().register((Class) List.class,
                (TypeHandler) new JacksonTypeHandler(Object.class));
        configuration.getTypeHandlerRegistry().register((Class) ExecutorDTO.class,
                (TypeHandler) new JacksonTypeHandler(Object.class));
        configuration.getTypeHandlerRegistry().register(
                (Class) com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardScopeConfig.class,
                (TypeHandler) new JacksonTypeHandler(Object.class));
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        TableInfoHelper.initTableInfo(assistant, AppMarketAppOrderDO.class);
    }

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

    @Test
    @DisplayName("窗口内去重订单数")
    void countOrders_returnsCount() {
        when(appMarketAppOrderDAO.selectObjs(any())).thenReturn(List.of(3L));

        int count = appMarketAppOrderRepository.countOrders(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE,
                LocalDateTime.of(2026, 12, 1, 0, 0), LocalDateTime.of(2027, 1, 1, 0, 0));

        assertEquals(3, count);
    }

    @Test
    @DisplayName("窗口无订单: 订单数为 0")
    void countOrders_emptyReturnsZero() {
        when(appMarketAppOrderDAO.selectObjs(any())).thenReturn(List.of());

        int count = appMarketAppOrderRepository.countOrders(AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE,
                LocalDateTime.of(2026, 12, 1, 0, 0), LocalDateTime.of(2027, 1, 1, 0, 0));

        assertEquals(0, count);
    }

    @Test
    @DisplayName("窗口内商品 SPU 跨行去重")
    void listSpuIds_dedupesAcrossRows() {
        when(appMarketAppOrderDAO.selectList(any())).thenReturn(List.of(
                orderRow(List.of(9101L, 9102L)), orderRow(List.of(9102L, 9103L))));

        List<Long> spuIds = appMarketAppOrderRepository.listSpuIds(
                AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE,
                LocalDateTime.of(2026, 12, 1, 0, 0), LocalDateTime.of(2027, 1, 1, 0, 0));

        assertEquals(Set.of(9101L, 9102L, 9103L), new HashSet<>(spuIds));
    }

    @Test
    @DisplayName("空商品集合行跳过: 只返回已记录商品")
    void listSpuIds_nullSpuIdsSkipped() {
        when(appMarketAppOrderDAO.selectList(any())).thenReturn(List.of(
                orderRow(null), orderRow(List.of(9101L))));

        List<Long> spuIds = appMarketAppOrderRepository.listSpuIds(
                AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE,
                LocalDateTime.of(2026, 12, 1, 0, 0), LocalDateTime.of(2027, 1, 1, 0, 0));

        assertEquals(List.of(9101L), spuIds);
    }

    @Test
    @DisplayName("窗口无订单: 商品集合为空")
    void listSpuIds_emptyReturnsEmpty() {
        when(appMarketAppOrderDAO.selectList(any())).thenReturn(List.of());

        List<Long> spuIds = appMarketAppOrderRepository.listSpuIds(
                AppMarketEnum.AppType.STORE_COMMISSION_TEMPLATE,
                LocalDateTime.of(2026, 12, 1, 0, 0), LocalDateTime.of(2027, 1, 1, 0, 0));

        assertEquals(List.of(), spuIds);
    }

    private AppMarketAppOrderDO orderRow(List<Long> spuIds) {
        AppMarketAppOrderDO row = new AppMarketAppOrderDO();
        row.setSpuIds(spuIds);
        return row;
    }
}
