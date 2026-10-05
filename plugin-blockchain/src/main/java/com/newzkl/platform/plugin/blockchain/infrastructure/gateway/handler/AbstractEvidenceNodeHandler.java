package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.newzkl.platform.plugin.blockchain.domain.adapt.handler.EvidenceNodeHandler;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;

/**
 * 上链节点 handler 公共组装基类
 *
 * <p>收敛"提取业务编号 → 组装记录(bizType/bizNo/content=原文)"的通用流程,
 * 子类只声明来源事件与 bizType/bizNoField; 个性化组装(如身份细分)可绕开
 * {@link #baseRecord} 自行组装</p>
 *
 * @author noah
 */
@Slf4j
public abstract class AbstractEvidenceNodeHandler implements EvidenceNodeHandler {

    /**
     * 通用组装: 提取业务编号并镜像原文
     *
     * @param message    消息负载原文 (进 content, 即摘要对象)
     * @param payload    负载 JSON
     * @param bizType    存证业务类型
     * @param bizNoField 负载中业务编号字段名
     * @return 待上链记录 (缺业务编号返回 empty, 不产生脏记录)
     */
    protected Optional<BlockEvidenceDTO> baseRecord(String message, JSONObject payload,
                                                    EvidenceBizType bizType, String bizNoField) {
        String bizNo = payload.getStr(bizNoField);
        if (StrUtil.isEmpty(bizNo)) {
            log.warn("节点命中但负载缺业务编号字段, bizNode : {}, bizNoField : {}", bizType.name(), bizNoField);
            return Optional.empty();
        }
        BlockEvidenceDTO record = new BlockEvidenceDTO();
        record.setBizType(bizType.getCode());
        record.setBizNo(bizNo);
        record.setContent(message);
        return Optional.of(record);
    }
}
