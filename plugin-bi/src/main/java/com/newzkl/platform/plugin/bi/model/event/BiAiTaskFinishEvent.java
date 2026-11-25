package com.newzkl.platform.plugin.bi.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * AI 任务完成事件(BI 独立负载类, 字段与生产端 {@code AiTaskFinishEvent} 同名按名反序列化)
 *
 * <p>生图一次任务一条, 视频批次全部终态后一批一条; BI 侧按事件携带的成功数量累计生成内容数量,
 * 只覆盖任务号/账号/场景/数量/完成时间等统计必需字段</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiAiTaskFinishEvent implements Serializable {

    /** 本平台任务号(视频为批次号) */
    private String taskNo;

    /** 账号 ID(发起任务的供应商账号) */
    private Long accountId;

    /** 场景代码(生图/生视频取场景编码 name, 标题固定 PRODUCT_TITLE) */
    private String scene;

    /** 成功数量(生图为实际转存张数, 视频为批次成功条数, 标题为返回组数) */
    private Integer quantity;

    /** 业务发生时间(任务成功时刻) */
    private LocalDateTime finishTime;
}
