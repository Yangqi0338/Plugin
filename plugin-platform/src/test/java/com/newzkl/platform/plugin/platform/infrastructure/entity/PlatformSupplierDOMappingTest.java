package com.newzkl.platform.plugin.platform.infrastructure.entity;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableFieldInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.newzkl.platform.base.biz.supplier.infrastructure.entity.SupplierDO;
import com.newzkl.platform.base.common.ddd.facade.CompanyInfoVO;
import com.newzkl.platform.base.biz.supplier.model.vo.SupplierExt;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigVO;
import com.newzkl.platform.base.common.ddd.model.dto.ExecutorDTO;
import com.newzkl.platform.base.common.core.migrate.AutoTableAdapter;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.MybatisPlusConfig;
import com.newzkl.platform.base.common.core.mybatis.handler.MoneyTypeHandler;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.autotable.core.AutoTableGlobalConfig;
import org.dromara.mpe.magic.MybatisPlusProperties;
import org.dromara.autotable.core.config.PropertyConfig;
import org.dromara.autotable.core.utils.BeanClassUtil;
import org.dromara.autotable.core.utils.TableMetadataHandler;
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
 * 总平台供应商 DO 继承 biz DO 的映射测试
 */
class PlatformSupplierDOMappingTest {

    private static TableInfo supplierTable;

    private static TableInfo platformSupplierTable;

    @BeforeAll
    static void init() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        // 运行期由 MPE 为 @JsonSerializable 字段注册, 单测手动补齐
        List.of(ExecutorDTO.class, CompanyInfoVO.class, SettlementConfigVO.class, SupplierExt.class)
                .forEach(type -> configuration.getTypeHandlerRegistry().register(type, JacksonTypeHandler.class));
        configuration.getTypeHandlerRegistry().register(Money.class, MoneyTypeHandler.class);
        supplierTable = TableInfoHelper.initTableInfo(new MapperBuilderAssistant(configuration, "biz"), SupplierDO.class);
        platformSupplierTable = TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(configuration, "plugin"), PlatformSupplierDO.class);

        // 运行期由 MPE 从 mybatis-plus 配置同步, 单测按默认驼峰转下划线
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
    void bothEntitiesResolveToSupplierTable() {
        assertEquals("supplier", MybatisPlusConfig.buildTableName(supplierTable.getTableName()));
        assertEquals("supplier", MybatisPlusConfig.buildTableName(platformSupplierTable.getTableName()));
        assertEquals(TableMetadataHandler.getTableName(SupplierDO.class),
                TableMetadataHandler.getTableName(PlatformSupplierDO.class));
    }

    @Test
    void bizEntityDoesNotReadOrWriteTenantId() {
        assertFalse(columns(supplierTable).contains("tenant_id"));
    }

    @Test
    void pluginEntityMapsAllBizColumnsPlusTenantId() {
        Set<String> pluginColumns = columns(platformSupplierTable);

        assertTrue(pluginColumns.containsAll(columns(supplierTable)));
        assertTrue(pluginColumns.contains("tenant_id"));
        assertTrue(pluginColumns.contains("platform_audit_state"));
        assertFalse(pluginColumns.contains("channel_audit_state"));
        assertFalse(pluginColumns.contains("platform_audit_remark"));
        assertFalse(pluginColumns.contains("channel_audit_remark"));
    }

    @Test
    void autoTableBuildsParentPrivateColumnsForPluginEntity() {
        Set<String> fields = BeanClassUtil.sortAllFieldForColumn(PlatformSupplierDO.class).stream()
                .map(Field::getName)
                .collect(Collectors.toSet());

        assertTrue(fields.contains("tenantId"));
        assertTrue(fields.contains("platformAuditState"));
        assertFalse(fields.contains("clientId"));
        assertFalse(fields.contains("channelAuditState"));
        assertTrue(fields.contains("auditState"), "父类 private 字段必须参与建表, 否则 AutoTable 视其为多余列: " + fields);
        assertTrue(fields.contains("name"), "父类 private 字段必须参与建表: " + fields);
    }

    private static Set<String> columns(TableInfo tableInfo) {
        return tableInfo.getFieldList().stream().map(TableFieldInfo::getColumn).collect(Collectors.toSet());
    }
}
