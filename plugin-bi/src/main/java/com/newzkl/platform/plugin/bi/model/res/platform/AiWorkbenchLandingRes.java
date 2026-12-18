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
     * @ext 口径 = BI 6 大数据集宽表累计记录数合计 (实时+日表 TOTAL), 全平台不加主体过滤
     */
    private Long dataAssetCount;

    /**
     * 当前区块高度
     *
     * @ext 口径 = 存证表上链成功记录 block_height 最大值, 经存证域端口直查
     */
    private Long blockHeight;
}
