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

    @Test
    @DisplayName("AI供应商营销图查询侧按2+2脱敏")
    void aiSupplierMaskOnRender() {
        String content = DynamicQueryDomainImpl.render(DynamicEnum.Type.AI_IMAGE_SUPPLIER,
                row(DynamicEnum.Type.AI_IMAGE_SUPPLIER, "12345612", 5L, null));
        assertEquals("AI生图 供应商（12****12）已生成（5）张商品营销图", content);
    }

    @Test
    @DisplayName("AI SPU展示码查询侧固定SPU前缀与后4位")
    void aiSpuMaskOnRender() {
        assertEquals("AI生图 商品（SPU****6234）主图优化任务已完成",
                DynamicQueryDomainImpl.render(DynamicEnum.Type.AI_IMAGE_MAIN_OPT,
                        row(DynamicEnum.Type.AI_IMAGE_MAIN_OPT, "6234", null, null)));
        assertEquals("AI视频 商品（SPU****7641）讲解视频生成完成",
                DynamicQueryDomainImpl.render(DynamicEnum.Type.AI_VIDEO_SPU,
                        row(DynamicEnum.Type.AI_VIDEO_SPU, "7641", null, null)));
    }

    @Test
    @DisplayName("AI标题单日按组数渲染")
    void aiTitleDailyTemplate() {
        assertEquals("AI助手 今日已生成（168）组商品标题建议",
                DynamicQueryDomainImpl.render(DynamicEnum.Type.AI_TITLE_DAILY,
                        row(DynamicEnum.Type.AI_TITLE_DAILY, null, 168L, null)));
    }

    @Test
    @DisplayName("带货视频批次替换 duration 与 metric")
    void batchVideoTemplate() {
        DynamicDO row = new DynamicDO();
        row.setEventType(DynamicEnum.Type.AI_VIDEO_BATCH);
        row.setMetricValue(2L);
        row.setDurationSeconds(15);
        row.setBizNo("batch-1");

        String content = DynamicQueryDomainImpl.render(DynamicEnum.Type.AI_VIDEO_BATCH, row);

        assertEquals("AI视频（15）秒带货视频 ×（2）已生成并加入素材库", content);
    }
}
