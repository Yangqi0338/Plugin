package com.newzkl.platform.plugin.notification.domain.service.impl;

import com.newzkl.platform.plugin.notification.model.enums.DynamicEnum;
import io.soabase.recordbuilder.core.RecordBuilder;

import java.time.LocalDateTime;

/**
 * 事件转写原始行参数
 *
 * @param type          动态类型
 * @param accountType   主体类型, 可空
 * @param bizNo         业务单据编号(唯一键成分)
 * @param occurredAt    业务事件时间
 * @param metric        统计数值, 非统计类型传 null
 * @param displaySource 展示码源串原文, 与 bizNo 可不同(凭证核验存凭证编号)
 * @param subject       展示主体名快照, 可空(核验事件无)
 * @param durationSeconds 视频时长(秒), 仅 306 使用, 可空
 */
@RecordBuilder
record DynamicRawEvent(
        DynamicEnum.Type type,
        Integer accountType,
        String bizNo,
        LocalDateTime occurredAt,
        Long metric,
        String displaySource,
        String subject,
        Integer durationSeconds) {
}
