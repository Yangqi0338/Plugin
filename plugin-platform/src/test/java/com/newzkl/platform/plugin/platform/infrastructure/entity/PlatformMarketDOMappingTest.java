package com.newzkl.platform.plugin.platform.infrastructure.entity;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableFieldInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.newzkl.platform.base.biz.market.infrastructure.entity.MarketDO;
import com.newzkl.platform.base.common.core.migrate.AutoTableAdapter;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.MybatisPlusConfig;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.autotable.core.AutoTableGlobalConfig;
import org.dromara.autotable.core.config.PropertyConfig;
import org.dromara.autotable.core.utils.BeanClassUtil;
import org.dromara.autotable.core.utils.TableMetadataHandler;
import org.dromara.mpe.magic.MybatisPlusProperties;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 自营平台市场 DO 继承 biz DO 的映射测试
 */
class PlatformMarketDOMappingTest {

    private static TableInfo marketTable;

    private static TableInfo platformMarketTable;

    @BeforeAll
    static void init() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        configuration.getTypeHandlerRegistry().register(ExecutorDTO.class, JacksonTypeHandler.class);
        configuration.getTypeHandlerRegistry().register(Money.class, MoneyTypeHandler.class);
        marketTable = TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, "biz"), MarketDO.class);
        platformMarketTable = TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(configuration, "plugin"), PlatformMarketDO.class);

        MybatisPlusProperties.mapUnderscoreToCamelCase = true;
        MybatisPlusProperties.tableUnderline = true;
        AutoTableGlobalConfig.instance().setAutoTableProperties(new PropertyConfig());
        AutoTableAdapter adapter = new AutoTableAdapter(List.of());
        AutoTableGlobalConfig.instance().setAutoTableAnnotationFinder(adapter);
        AutoTableGlobalConfig.instance().setAutoTableMetadataAdapter(adapter);
    }

    @AfterAll
    static void clear() {
        AutoTableGlobalConfig.clear();
    }

    @Test
    void bothEntitiesResolveToMarketTable() {
        assertEquals("market", MybatisPlusConfig.buildTableName(marketTable.getTableName()));
        assertEquals("market", MybatisPlusConfig.buildTableName(platformMarketTable.getTableName()));
        assertEquals(TableMetadataHandler.getTableName(MarketDO.class),
                TableMetadataHandler.getTableName(PlatformMarketDO.class));
    }

    @Test
    void bizEntityDoesNotReadOrWriteTenantId() {
        assertFalse(columns(marketTable).contains("tenant_id"));
    }

    @Test
    void pluginEntityMapsAllBizColumnsPlusTenantId() {
        Set<String> pluginColumns = columns(platformMarketTable);

        assertTrue(pluginColumns.containsAll(columns(marketTable)));
        assertTrue(pluginColumns.contains("tenant_id"));
    }

    @Test
    void autoTableBuildsParentPrivateColumnsForPluginEntity() {
        Set<String> fields = BeanClassUtil.sortAllFieldForColumn(PlatformMarketDO.class).stream()
                .map(Field::getName)
                .collect(Collectors.toSet());

        assertTrue(fields.contains("tenantId"));
        assertTrue(fields.contains("marketName"), "父类 private 字段必须参与建表: " + fields);
        assertTrue(fields.contains("marketType"), "父类 private 字段必须参与建表: " + fields);
    }

    private static Set<String> columns(TableInfo tableInfo) {
        return tableInfo.getFieldList().stream().map(TableFieldInfo::getColumn).collect(Collectors.toSet());
    }
}
