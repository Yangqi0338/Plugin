package com.newzkl.platform.plugin.bi.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 学习内容访问事件(BI 侧镜像)
 *
 * <p>一行消息 = 一次登录用户的学习内容详情访问; 字段名与生产端负载保持一致以便 JSON 反序列化</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiLearningContentVisitEvent implements Serializable {

    /** 学习内容主键 */
    private Long courseId;

    /** 访问人账号ID(生产端仅登录访问投递, 不会为空) */
    private Long accountId;

    /** 访问时间(业务发生时间, 迟到消息口径以它为准) */
    private LocalDateTime visitTime;
}
