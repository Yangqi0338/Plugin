package com.newzkl.platform.plugin.bi.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * AI 生成任务事件(BI 独立负载类, 字段与生产端 {@code AiGenerateEvent} 同名按名反序列化)
 *
 * <p>一次生图/生视频任务一条; BI 侧每收到一条即调用次数 +1, 生成内容数量由完成事件累计</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiAiGenerateEvent implements Serializable {

    /** 业务类型(生图/生视频) */
    private String bizType;

    /** 本平台任务号 */
    private String taskNo;

    /** 账号 ID */
    private Long accountId;

    /** 使用的模型 ID */
    private Long modelId;

    /** 场景代码 */
    private String scene;

    /** 计费数量 */
    private Integer quantity;

    /** 业务发生时间(任务创建时刻) */
    private LocalDateTime occurredAt;
}
