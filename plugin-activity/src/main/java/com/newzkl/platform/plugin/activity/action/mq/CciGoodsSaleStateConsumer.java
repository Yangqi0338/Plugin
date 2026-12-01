package com.newzkl.platform.plugin.activity.action.mq;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.goods.model.goods.event.GoodsSaleStateEvent;
import com.newzkl.platform.plugin.activity.domain.service.CciActivityDomain;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Map;

/**
 * 商品销售状态联动 CCI 活动商品失效标记消费者
 *
 * <p>消费 {@code GOODS_SPU_STATE_EVENT}: SPU 下架联动其活动商品行置失效, 重新上架恢复正常;
 * 联动在领域侧覆盖写幂等, 受影响活动写后删缓存; 异常交框架重试</p>
 *
 * @author noah
 */
@Slf4j
@MQConsumer(consumerGroup = MQ.Tag.CCI_ACTIVITY_GOODS_STATE_MESSAGE, tag = MQ.Tag.GOODS_SPU_STATE_EVENT)
public class CciGoodsSaleStateConsumer extends AbstractMessageMQPushConsumer<GoodsSaleStateEvent> {

    @Autowired
    private CciActivityDomain cciActivityDomain;

    /**
     * 处理商品销售状态变更事件, 联动活动商品失效标记
     *
     * @param event  商品销售状态变更事件
     * @param extMap 消息扩展参数
     */
    @Override
    public void remoteProcess(GoodsSaleStateEvent event, Map<String, Object> extMap) {
        List<Long> spuIdList = event == null ? null : event.getSpuIdList();
        if (CollUtil.isEmpty(spuIdList) || event.getNewState() == null) {
            log.warn("[market][cci-goods-state] 商品销售状态事件缺少 spuId 或新状态, 跳过联动");
            return;
        }
        SpuEnum.State newState = SpuEnum.State.getByCode(event.getNewState());
        if (newState == null) {
            log.warn("[market][cci-goods-state] 商品销售状态事件新状态无法识别, 跳过联动: newState={}", event.getNewState());
            return;
        }
        cciActivityDomain.syncGoodsValidFlag(spuIdList, newState);
    }
}
