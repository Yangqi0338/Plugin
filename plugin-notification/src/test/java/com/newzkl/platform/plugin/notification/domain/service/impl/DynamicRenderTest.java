package com.newzkl.platform.plugin.notification.domain.service.impl;

import com.newzkl.platform.plugin.notification.infrastructure.entity.DynamicDO;
import com.newzkl.platform.plugin.notification.model.enums.DynamicEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@link DynamicQueryDomainImpl} 模板渲染测试
 *
 * @author noah
 */
@DisplayName("动态文案模板渲染")
class DynamicRenderTest {

    /**
     * 构造动态行
     *
     * @param type        动态类型
     * @param displayNo   展示码原文, 可空
     * @param metricValue 统计数值, 可空
     * @param subject     主体名快照, 可空
     * @return 动态行
     */
    private static DynamicDO row(DynamicEnum.Type type, String displayNo, Long metricValue, String subject) {
        DynamicDO row = new DynamicDO();
        row.setEventType(type);
        row.setDisplayNo(displayNo);
        row.setMetricValue(metricValue);
        row.setSubject(subject);
        row.setBizNo("DD12340871");
        return row;
    }

    @Test
    @DisplayName("逐条类型替换打码后 displayNo 占位符")
    void itemTemplateDisplayNo() {
        String content = DynamicQueryDomainImpl.render(DynamicEnum.Type.PAY_CERT,
                row(DynamicEnum.Type.PAY_CERT, "DD12340871", null, null));
        assertEquals("订单 [DD****0871] 支付凭证已上链", content);
    }

    @Test
    @DisplayName("统计类型替换 metric 占位符, 缺失变量置空")
    void statTemplateMetric() {
        String content = DynamicQueryDomainImpl.render(DynamicEnum.Type.GOODS_CHAIN_DAILY,
                row(DynamicEnum.Type.GOODS_CHAIN_DAILY, null, 128L, null));
        assertEquals("今日已有 [128] 件商品完成可信登记", content);
    }

    @Test
    @DisplayName("主体名快照存在时直接替换 subject 占位符")
    void subjectPresentUsedDirectly() {
        String content = DynamicQueryDomainImpl.render(DynamicEnum.Type.GOODS_CHAIN_DETAIL,
                row(DynamicEnum.Type.GOODS_CHAIN_DETAIL, "DD12340871", null, "有机苹果"));
        assertEquals("商品 有机苹果 已完成可信登记", content);
    }

    @Test
    @DisplayName("主体名快照缺失时降级打码展示码")
    void subjectEmptyDegradesDisplayNo() {
        String content = DynamicQueryDomainImpl.render(DynamicEnum.Type.GOODS_CHAIN_DETAIL,
                row(DynamicEnum.Type.GOODS_CHAIN_DETAIL, "商12340871", null, null));
        assertEquals("商品 商1***0871 已完成可信登记", content);
    }
}
