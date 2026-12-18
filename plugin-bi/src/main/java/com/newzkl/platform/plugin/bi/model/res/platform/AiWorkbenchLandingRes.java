package com.newzkl.platform.plugin.bi.model.res.platform;

import lombok.Data;

import java.io.Serializable;

/**
 * 数字中台 AI 工作台落地页统计 Res
 *
 * <p>落地页顶部三卡片指标, 非登录开放查询 (入口侧 Nacos platform.secure.skipUrl 放行本接口路径)</p>
 */
@Data
public class AiWorkbenchLandingRes implements Serializable {

    /**
     * 入驻供应商数
     *
     * @ext 口径 = BI 主体宽表供应商主体 participant_count 全量累计, 注册成功即 +1 只加不减
     */
    private Long supplierCount;

    /**
     * 链上存证数
     *
     * @ext 口径 = 成功存证事件条数, 存证总览累计 (上链成功/已核验记录)
     */
    private Long evidenceCount;

    /**
     * 今日 AI 生成次数
     *
     * @ext 口径 = BI AI 概览宽表当日 call_count 合计, 6 个 AI 场景数据集汇总; 只读实时宽表不含历史日表
     */
    private Long todayAiCount;

    /**
     * 数据资产登记数
     *
     * @ext TODO 口径未标注, 数据源待业务口径定稿后补充, 当前恒为 null
     */
    private Long dataAssetCount;

    /**
     * 区块高度
     *
     * @ext TODO BI 侧无区块高度数据源 (block_height 落 plugin-blockchain block_evidence, 介质未返回时为 null), 接源需评估跨插件依赖或宽表加列, 当前恒为 null
     */
    private Long blockHeight;
}
