package com.newzkl.platform.plugin.bi.model.enums;

import com.newzkl.platform.plugin.bi.model.res.platform.AiWorkbenchLandingRes;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * AI 工作台统计卡片演示数据类型枚举
 *
 * <p>与 {@link AiWorkbenchLandingRes} 展示字段一一对应; writer 直连 setter
 * 完成展示值叠加(真实值+演示值), 避免字符串映射漂移</p>
 */
@Getter
@AllArgsConstructor
public enum WorkbenchStatTypeEnum {
    /** 入驻供应商 */
    SUPPLIER("入驻供应商",
            AiWorkbenchLandingRes::getSupplierCount, AiWorkbenchLandingRes::setSupplierCount),
    /** 链上存证 */
    EVIDENCE("链上存证",
            AiWorkbenchLandingRes::getEvidenceCount, AiWorkbenchLandingRes::setEvidenceCount),
    /** 今日 AI 生成 */
    TODAY_AI("今日AI生成",
            AiWorkbenchLandingRes::getTodayAiCount, AiWorkbenchLandingRes::setTodayAiCount),
    /** 数据资产登记 */
    DATA_ASSET("数据资产登记",
            AiWorkbenchLandingRes::getDataAssetCount, AiWorkbenchLandingRes::setDataAssetCount),
    /** 当前区块高度 */
    BLOCK_HEIGHT("当前区块高度",
            AiWorkbenchLandingRes::getBlockHeight, AiWorkbenchLandingRes::setBlockHeight);

    /**
     * 配置页展示名
     */
    private final String label;

    /**
     * 真实值读取器
     */
    private final Function<AiWorkbenchLandingRes, Long> reader;

    /**
     * 展示值写入器: (展示 Res, 叠加后展示值)
     */
    private final BiConsumer<AiWorkbenchLandingRes, Long> writer;
}
