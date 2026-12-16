package com.newzkl.platform.plugin.openapi.application.mq;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson.JSON;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Map;

/**
 * 开发者回调消费基类
 *
 * <p>模板方法固化「过滤 → 反查收件人 → 组装出站体 → 逐个 POST → 失败记账」五步,
 * 子类只声明自己的 tag/消费组与三个钩子。原 {@code DeveloperNotifyConsumer} 是
 * 中继第二跳的单一 consumer, 已随本 task 删除</p>
 *
 * @param <T> 业务事件负载类型 子类必须写出泛型实参 否则消息静默丢弃
 * @author KC
 */
@Slf4j
public abstract class AbstractDeveloperNotifyConsumer<T> extends AbstractMessageMQPushConsumer<T> {

    @Autowired
    private DeveloperNotifySender sender;

    @Override
    public final void remoteProcess(T message, Map<String, Object> extMap) {
        if (message == null || !accept(message)) {
            return;
        }
        for (T part : split(message)) {
            dispatch(part, extMap);
        }
    }

    protected List<T> split(T message) {
        return List.of(message);
    }

    private void dispatch(T message, Map<String, Object> extMap) {
        List<Long> accountIdList = accountIdList(message);
        if (CollUtil.isEmpty(accountIdList)) {
            log.info("开发者通知跳过 无订阅者 event={}", message);
            return;
        }
        String requestBody = JSON.toJSONString(body(message, extMap));
        for (Long accountId : accountIdList) {
            sender.send(accountId, requestBody);
        }
    }

    /**
     * 是否关心这条事件
     *
     * <p>默认全收 订单侧三个 consumer 覆写成 CHANNEL 闸门</p>
     *
     * @param message 业务事件负载
     * @return true 继续处理
     */
    protected boolean accept(T message) {
        return true;
    }

    /**
     * 反查本条事件的收件人账户ID列表
     *
     * @param message 业务事件负载
     * @return 收件人账户ID列表 空表示无人订阅
     */
    protected abstract List<Long> accountIdList(T message);

    /**
     * 组装出站 HTTP 契约体
     *
     * <p>返回值直接被序列化为请求 body 不再包任何信封</p>
     *
     * @param message 业务事件负载
     * @param extMap  MQ 扩展属性 仅供日志 不得据此改动 body 结构
     * @return 出站契约体对象
     */
    protected abstract Object body(T message, Map<String, Object> extMap);
}
