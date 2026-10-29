package com.newzkl.platform.plugin.blockchain.action.controller;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.dto.LocalMessageDTO;
import com.newzkl.platform.base.common.core.mq.model.exception.MQException;
import com.newzkl.platform.plugin.blockchain.config.BlockchainEvidenceProperties;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import com.newzkl.platform.plugin.blockchain.infrastructure.gateway.BlockchainMQProducer;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 区块链任务手动触发控制器
 *
 * <p>上链存证定时任务(blockchainEvidence)的手动入口 + 消息联调发送,
 * 供开发环境验证链路与补数用</p>
 */
@Slf4j
@RestController
@RequestMapping("/blockchain/test")
@RequiredArgsConstructor
public class BlockchainTestController {

    private final EvidenceDomain evidenceDomain;

    /**
     * 带上链钩子的 MQ 生产者
     */
    private final BlockchainMQProducer blockchainMQProducer;

    /**
     * 处理待上链记录 (手动触发, 与定时任务 blockchainEvidence 同一业务)
     *
     * <p>执行一轮完整处理: 扣费段(WAIT→CHAINING) → 上链段(CHAINING→SUCCESS),
     * 单条失败不中断本轮, 口径与任务侧一致; 等不到定时调度时用它本地验证/补数</p>
     *
     * @return 本轮处理结果 (扣费/上链条数)
     */
    @PostMapping("/evidenceProcess")
    public PlatformResult<EvidenceProcessVO> evidenceProcess() {
        int charged = evidenceDomain.chargeWaiting(BlockchainEvidenceProperties.batchSize);
        List<BlockEvidenceDTO> chaining = evidenceDomain.listChaining(BlockchainEvidenceProperties.batchSize);
        int success = 0;
        for (BlockEvidenceDTO record : chaining) {
            // 失败处理(日志+markFail)内聚在 process 内部, 调用侧纯派发
            if (evidenceDomain.process(record)) {
                success++;
            }
        }
        log.info("evidenceProcess 手动触发完成 扣费 {}/{}, 上链 {}/{}", charged, BlockchainEvidenceProperties.batchSize, success, chaining.size());
        EvidenceProcessVO vo = new EvidenceProcessVO();
        vo.setCharged(charged);
        vo.setScanCount(chaining.size());
        vo.setSuccess(success);
        return PlatformResult.success(vo);
    }

    /**
     * 待上链处理结果
     */
    @Data
    public static class EvidenceProcessVO {

        /**
         * 本轮扣费成功条数 (WAIT→CHAINING)
         */
        private Integer charged;

        /**
         * 本轮扫描到的上链中记录数
         */
        private Integer scanCount;

        /**
         * 本轮上链成功条数 (CHAINING→SUCCESS)
         */
        private Integer success;
    }

    /**
     * 同步发送消息 (经上链节点分发钩子)
     *
     * <p>tag 命中上链节点则先落存证记录再投递 MQ, 如物流发货节点:
     * topic 不传走默认 topic</p>
     *
     * @param req 发送请求 (tag + 消息 JSON, topic 可空)
     * @return MQ 发送结果
     * @throws MQException 发送异常
     */
    @PostMapping("/syncSend")
    public PlatformResult<SendResult> syncSend(@RequestBody TestSendReq req) throws MQException {
        LocalMessageDTO dto = new LocalMessageDTO();
        dto.setTopic(StrUtil.blankToDefault(req.getTopic(), MQUtil.getDefaultTopic()));
        dto.setTag(req.getTag());
        dto.setMessageContent(req.getMessageContent());
        return PlatformResult.success(blockchainMQProducer.syncSend(dto));
    }

    /**
     * 同步发送请求体
     */
    @Data
    public static class TestSendReq {

        /**
         * 消息 tag (如 order:delivery)
         */
        private String tag;

        /**
         * 消息内容 JSON (如 {"outOrderNo":"OD20261029001","channelId":1,"orderType":"MEMBER","expressName":"顺丰速运","expressNo":"SF123"})
         */
        private String messageContent;

        /**
         * 消息 topic (可空, 默认取 MQ 配置 topic)
         */
        private String topic;
    }
}
