package com.newzkl.platform.plugin.notification.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 站内信相关枚举
 *
 * @author KC
 */
public class NotificationEnum {

    private NotificationEnum() {
    }

    /**
     * 站内信类别
     */
    @Getter
    @AllArgsConstructor
    public enum Category implements IEnum<Integer> {
        /** 通知: 平台发起, 绑定文章 */
        NOTICE(1, "通知"),
        /** 提醒: 已发生的业务事件, 预留 */
        REMIND(2, "提醒"),
        /** 预警: 阈值类状态, 预留 */
        WARNING(3, "预警"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }

    /**
     * 下发范围
     */
    @Getter
    @AllArgsConstructor
    public enum Scope implements IEnum<Integer> {
        /** 全站 */
        ALL(1, "全站"),
        /** 按身份或客户端筛选 */
        FILTER(2, "按身份/客户端"),
        /** 指定账号 */
        ACCOUNT(3, "指定账号"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }

    /**
     * 通知状态
     */
    @Getter
    @AllArgsConstructor
    public enum Status implements IEnum<Integer> {
        /** 草稿 */
        DRAFT(0, "草稿"),
        /** 已发布 */
        PUBLISHED(1, "已发布"),
        /** 已撤回 */
        REVOKED(2, "已撤回"),
        ;
        @EnumValue
        @JsonValue
        private final Integer code;
        private final String value;
    }
}
