package com.newzkl.platform.plugin.notification.domain.service.impl;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * {@link DynamicDomainImpl#subjectName} 主体名称提取测试
 *
 * @author noah
 */
@DisplayName("主体快照名称提取 (兼容快照 JSON 与老格式纯名称串)")
class DynamicSubjectNameTest {

    @Test
    @DisplayName("快照 JSON 取 name 字段")
    void jsonSubject_extractsName() {
        assertEquals("有机苹果", DynamicDomainImpl.subjectName(
                "{\"name\":\"有机苹果\",\"spuId\":9527,\"img\":\"https://cdn.example.com/a.jpg\",\"code\":\"SP001\"}"));
    }

    @Test
    @DisplayName("老格式纯名称串原样返回")
    void plainSubject_returnedAsIs() {
        assertEquals("有机苹果", DynamicDomainImpl.subjectName("有机苹果"));
    }

    @Test
    @DisplayName("JSON 解析失败或无 name 键整串降级, 空白返回 null")
    void degenerateCases() {
        assertEquals("{\"broken\":", DynamicDomainImpl.subjectName("{\"broken\":"));
        assertEquals("{\"other\":\"x\"}", DynamicDomainImpl.subjectName("{\"other\":\"x\"}"));
        assertNull(DynamicDomainImpl.subjectName(null));
        assertNull(DynamicDomainImpl.subjectName(" "));
    }
}
