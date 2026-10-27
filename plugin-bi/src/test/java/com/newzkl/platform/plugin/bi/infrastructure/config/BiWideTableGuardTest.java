package com.newzkl.platform.plugin.bi.infrastructure.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/**
 * BI 宽表实体与运行时表名守卫测试
 *
 * <p>不启动 Spring、不连接数据库: 仅扫描 classpath 实体, 校验物理 Dws 实体的 {@code @TableName} 集合
 * 与 {@code DwsDayArchiveTask.WIDE_TABLES} 逻辑实体经 {@code TableNameResolver} 推导的表名集合是否完全一致;
 * 新增宽表漏注册或逻辑实体误加 {@code @TableName} 都会在此失败。</p>
 */
@DisplayName("BI 宽表实体与表名守卫")
class BiWideTableGuardTest {

    @Test
    @DisplayName("物理表清单与逻辑实体推导表名一致")
    void shouldPassGuard() {
        assertDoesNotThrow(() -> new BiWideTableGuard().run(null));
    }
}
