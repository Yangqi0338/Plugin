package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.repository;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import com.newzkl.platform.plugin.appmarket.infrastructure.dao.AppMarketAppOrderDAO;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketAppOrderDO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketAppOrderDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import org.apache.ibatis.builder.MapperBuilderAssistant;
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
import static org.mockito.Mockito.when;

/**
 * 应用订单仓储测试
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("应用订单仓储")
class AppMarketAppOrderRepositoryImplTest {

    @Mock
    private AppMarketAppOrderDAO appMarketAppOrderDAO;

    @InjectMocks
    private AppMarketAppOrderRepositoryImpl appMarketAppOrderRepository;

    @BeforeAll
    @SuppressWarnings({"unchecked", "rawtypes"})
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(Money.class, MoneyTypeHandler.class);
        configuration.getTypeHandlerRegistry().register((Class) java.util.List.class,
                (org.apache.ibatis.type.TypeHandler) new JacksonTypeHandler(Object.class));
        configuration.getTypeHandlerRegistry().register(
                (Class) com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO.class,
                (org.apache.ibatis.type.TypeHandler) new JacksonTypeHandler(Object.class));
        configuration.getTypeHandlerRegistry().register(
                (Class) com.newzkl.platform.plugin.appmarket.model.dto.AppMarketRewardScopeConfig.class,
                (org.apache.ibatis.type.TypeHandler) new JacksonTypeHandler(Object.class));
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        TableInfoHelper.initTableInfo(assistant, AppMarketAppOrderDO.class);
    }

    @Test
    @DisplayName("按订单查询待结算应用订单: 映射为 DTO")
    void listPendingByOrderId_mapsRows() {
        AppMarketAppOrderDO row = new AppMarketAppOrderDO();
        row.setId(11L);
        row.setOrderId(7001L);
        row.setAppId(300L);
        row.setStatus(AppMarketEnum.AppOrderStatus.PENDING_SETTLE);
        row.setGoodsAmount(Money.of("100"));
        when(appMarketAppOrderDAO.selectList(any())).thenReturn(List.of(row));

        List<AppMarketAppOrderDTO> result = appMarketAppOrderRepository.listPendingByOrderId(7001L);

        assertEquals(1, result.size());
        assertEquals(11L, result.get(0).getId());
        assertEquals(300L, result.get(0).getAppId());
        assertEquals(AppMarketEnum.AppOrderStatus.PENDING_SETTLE, result.get(0).getStatus());
    }

    @Test
    @DisplayName("判断订单是否已有应用订单")
    void existsByOrderId_returnsCount() {
        when(appMarketAppOrderDAO.selectCount(any())).thenReturn(1L);
        assertTrue(appMarketAppOrderRepository.existsByOrderId(7001L));

        when(appMarketAppOrderDAO.selectCount(any())).thenReturn(0L);
        assertFalse(appMarketAppOrderRepository.existsByOrderId(7001L));
    }

    @Test
    @DisplayName("条件推进已结算: 更新成功返回 true")
    void markSettled_updated_returnsTrue() {
        when(appMarketAppOrderDAO.update(any(), any())).thenReturn(1);

        assertTrue(appMarketAppOrderRepository.markSettled(11L));
    }

    @Test
    @DisplayName("条件推进已结算: 已是已结算返回 false")
    void markSettled_alreadySettled_returnsFalse() {
        when(appMarketAppOrderDAO.update(any(), any())).thenReturn(0);

        assertFalse(appMarketAppOrderRepository.markSettled(11L));
    }
}
