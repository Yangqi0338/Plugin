/**
 * 提醒类站内信入口（REMIND，预留）
 *
 * <p>提醒 = 已发生的业务事件，例如订单发货、售后驳回、结算到账。按 plugin-bi 的方式接入：
 * 本包为每个业务事件写一个 {@code @MQConsumer}，用自定义 consumerGroup（如 {@code notification-order-ship-message}）
 * 订阅业务已发布的 tag，接收方与取数节点由插件决定（例如订单事件里取 channelId 作为接收方）。
 * 组装出标题与指向后调用 {@code NotificationDomain} 写入：类别 {@code REMIND}，范围 {@code ACCOUNT}，
 * 指定接收方为对应 {@code accountId + identity}，复用现有收件、已读与 SSE 推送链路</p>
 *
 * <p>落地前需补：提醒正文来源（模板或业务摘要，本期通知只绑文章）、按 localMessageId 的幂等、
 * 发布无需人工审核的直发入口；本期不实现</p>
 *
 * @author KC
 */
package com.newzkl.platform.plugin.notification.action.mq;
