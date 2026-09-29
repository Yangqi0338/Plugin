package com.newzkl.platform.plugin.bi.infrastructure.config;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.plugin.bi.application.task.DwsDayArchiveTask;
import com.newzkl.platform.plugin.bi.infrastructure.dao.TableNameResolver;
import com.newzkl.platform.plugin.bi.infrastructure.entity.BIBaseDO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** BI 宽表实体与运行时表名一致性守卫 */
@Slf4j
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class BiWideTableGuard implements ApplicationRunner {

    private static final String ENTITY_PACKAGE = "com.newzkl.platform.plugin.bi.infrastructure.entity";
    private static final String WIDE_TABLE_PREFIX = "dws_";

    @Override
    public void run(ApplicationArguments args) {
        Set<String> declared = scanDeclaredTables();
        Set<String> expected = expectedTables(DwsDayArchiveTask.wideTables());
        if (!declared.equals(expected)) {
            Set<String> missing = difference(expected, declared);
            Set<String> extra = difference(declared, expected);
            log.error("BI 宽表实体与运行时表名不一致, missing={}, extra={}", missing, extra);
            throw new IllegalStateException("BI 宽表实体与 TableNameResolver 不一致");
        }
        verifyLogicalEntities();
        log.info("[BI] 宽表表名校验通过: {} 张表", declared.size());
    }

    private Set<String> scanDeclaredTables() {
        ClassPathScanningCandidateComponentProvider scanner =
                new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(TableName.class));
        Set<String> tables = new TreeSet<>();
        for (BeanDefinition definition : scanner.findCandidateComponents(ENTITY_PACKAGE)) {
            try {
                Class<?> entityClass = Class.forName(definition.getBeanClassName());
                if (!BIBaseDO.class.isAssignableFrom(entityClass)) {
                    continue;
                }
                TableName tableName = entityClass.getAnnotation(TableName.class);
                if (tableName != null && tableName.value().startsWith(WIDE_TABLE_PREFIX)) {
                    tables.add(tableName.value());
                }
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException("无法加载 BI 宽表实体: " + definition.getBeanClassName(), e);
            }
        }
        return tables;
    }

    private Set<String> expectedTables(List<Class<? extends BIBaseDO>> logicalEntities) {
        return logicalEntities.stream()
                .flatMap(entityClass -> Stream.of(
                        TableNameResolver.realtimeTable(entityClass),
                        TableNameResolver.dayTable(entityClass)))
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private void verifyLogicalEntities() {
        for (Class<? extends BIBaseDO> entityClass : DwsDayArchiveTask.wideTables()) {
            if (entityClass.getAnnotation(TableName.class) != null) {
                throw new IllegalStateException("逻辑 BI 实体不得声明 @TableName: " + entityClass.getName());
            }
        }
    }

    private Set<String> difference(Set<String> source, Set<String> other) {
        Set<String> result = new TreeSet<>(source);
        result.removeAll(other);
        return result;
    }
}
