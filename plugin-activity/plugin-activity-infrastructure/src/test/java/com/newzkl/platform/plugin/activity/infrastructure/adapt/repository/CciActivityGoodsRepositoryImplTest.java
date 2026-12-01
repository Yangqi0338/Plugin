package com.newzkl.platform.plugin.activity.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.newzkl.platform.plugin.activity.infrastructure.dao.CciActivityGoodsDAO;
import com.newzkl.platform.plugin.activity.infrastructure.entity.CciActivityGoodsDO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * CCI 活动商品仓储有效口径测试
 *
 * <p>只验证查询/更新包装器拼装与内存组装, 不连数据库;
 * 有效口径 = state 有效且 valid_flag 正常</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CCI 活动商品仓储有效口径与失效联动方法")
class CciActivityGoodsRepositoryImplTest {

    /**
     * 初始化实体表信息, 供 Lambda 列名解析使用
     *
     * <p>JSON 列与 Money 的 TypeHandler 由 {@code MybatisPlusConfig} 在容器内注册, 单测内手动补注册</p>
     */
    @BeforeAll
    static void initTableInfo() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(Money.class, MoneyTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, JacksonTypeHandler.class);
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        TableInfoHelper.initTableInfo(assistant, CciActivityGoodsDO.class);
    }

    @Mock
    private CciActivityGoodsDAO dao;

    private CciActivityGoodsRepositoryImpl repository;

    @BeforeEach
    void setUp() {
        repository = new CciActivityGoodsRepositoryImpl(dao);
    }

    @Test
    @DisplayName("listValidByActivityId 有效口径含失效标记过滤")
    @SuppressWarnings("unchecked")
    void listValidByActivityIdFiltersValidFlag() {
        when(dao.selectList(org.mockito.ArgumentMatchers.any())).thenReturn(List.of());
        repository.listValidByActivityId(1L);
        ArgumentCaptor<LambdaQueryWrapper<CciActivityGoodsDO>> captor =
                ArgumentCaptor.forClass((Class) LambdaQueryWrapper.class);
        verify(dao).selectList(captor.capture());
        String sql = captor.getValue().getSqlSegment().toUpperCase(Locale.ROOT);
        assertTrue(sql.contains("VALID_FLAG"), "有效口径必须过滤失效标记, 实际: " + sql);
        assertTrue(sql.contains("STATE"), "有效口径必须过滤人工移除, 实际: " + sql);
        assertTrue(sql.contains("ACTIVITY_ID"), "必须限定活动维度, 实际: " + sql);
    }

    @Test
    @DisplayName("listValidByGoodsIds 有效口径含失效标记过滤")
    @SuppressWarnings("unchecked")
    void listValidByGoodsIdsFiltersValidFlag() {
        when(dao.selectList(org.mockito.ArgumentMatchers.any())).thenReturn(List.of());
        repository.listValidByGoodsIds(List.of(10L, 11L));
        ArgumentCaptor<LambdaQueryWrapper<CciActivityGoodsDO>> captor =
                ArgumentCaptor.forClass((Class) LambdaQueryWrapper.class);
        verify(dao).selectList(captor.capture());
        String sql = captor.getValue().getSqlSegment().toUpperCase(Locale.ROOT);
        assertTrue(sql.contains("VALID_FLAG"), "有效口径必须过滤失效标记, 实际: " + sql);
        assertTrue(sql.contains("GOODS_ID IN"), "必须限定铺货行 ID 集, 实际: " + sql);
    }

    @Test
    @DisplayName("countValidByActivityId 有效口径含失效标记过滤")
    @SuppressWarnings("unchecked")
    void countValidByActivityIdFiltersValidFlag() {
        when(dao.selectCount(org.mockito.ArgumentMatchers.any())).thenReturn(5L);
        long count = repository.countValidByActivityId(1L);
        assertEquals(5L, count);
        ArgumentCaptor<LambdaQueryWrapper<CciActivityGoodsDO>> captor =
                ArgumentCaptor.forClass((Class) LambdaQueryWrapper.class);
        verify(dao).selectCount(captor.capture());
        String sql = captor.getValue().getSqlSegment().toUpperCase(Locale.ROOT);
        assertTrue(sql.contains("VALID_FLAG"), "有效计数必须过滤失效标记, 实际: " + sql);
    }

    @Test
    @DisplayName("listActivityIdsBySpuIds 去重返回活动 ID 集")
    void listActivityIdsBySpuIdsDistinct() {
        CciActivityGoodsDO row1 = new CciActivityGoodsDO();
        row1.setActivityId(1L);
        CciActivityGoodsDO row2 = new CciActivityGoodsDO();
        row2.setActivityId(1L);
        CciActivityGoodsDO row3 = new CciActivityGoodsDO();
        row3.setActivityId(2L);
        when(dao.selectList(org.mockito.ArgumentMatchers.any())).thenReturn(List.of(row1, row2, row3));
        List<Long> activityIds = repository.listActivityIdsBySpuIds(List.of(100L));
        assertEquals(List.of(1L, 2L), activityIds);
    }

    @Test
    @DisplayName("listActivityIdsBySpuIds 空集守卫不触 DAO")
    void listActivityIdsBySpuIdsEmptyGuard() {
        assertEquals(List.of(), repository.listActivityIdsBySpuIds(List.of()));
        verifyNoInteractions(dao);
    }

    @Test
    @DisplayName("updateValidFlagBySpuIds 按 SPU 集更新失效标记")
    @SuppressWarnings("unchecked")
    void updateValidFlagBySpuIds() {
        when(dao.update(org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.any())).thenReturn(3);
        int rows = repository.updateValidFlagBySpuIds(List.of(100L, 200L), com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum.GoodsFlag.INVALID);
        assertEquals(3, rows);
        ArgumentCaptor<LambdaUpdateWrapper<CciActivityGoodsDO>> captor =
                ArgumentCaptor.forClass((Class) LambdaUpdateWrapper.class);
        verify(dao).update(org.mockito.ArgumentMatchers.isNull(), captor.capture());
        String sqlSet = captor.getValue().getSqlSet().toUpperCase(Locale.ROOT);
        assertTrue(sqlSet.contains("VALID_FLAG"), "更新集必须写失效标记列, 实际: " + sqlSet);
        String sql = captor.getValue().getSqlSegment().toUpperCase(Locale.ROOT);
        assertTrue(sql.contains("SPU_ID"), "必须限定 SPU 维度, 实际: " + sql);
    }

    @Test
    @DisplayName("updateValidFlagBySpuIds 空集守卫返回 0")
    void updateValidFlagBySpuIdsEmptyGuard() {
        assertEquals(0, repository.updateValidFlagBySpuIds(List.of(), com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum.GoodsFlag.INVALID));
        verifyNoInteractions(dao);
    }
}
