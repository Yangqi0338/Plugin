package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.blockchain.domain.adapt.handler.EvidenceNodeHandler;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

/**
 * 上链节点 handler 模板基类
 *
 * @author noah
 */
@Slf4j
public abstract class AbstractEvidenceNodeHandler implements EvidenceNodeHandler {

    /**
     * 存证业务类型 (event 默认取其事件键, 上链归属角色取其 chainRoles)
     */
    private final BizType bizType;

    /**
     * 负载中业务编号字段名 (如 spuId/orderId/outOrderNo)
     */
    private final String bizNoField;

    protected AbstractEvidenceNodeHandler(BizType bizType, String bizNoField) {
        this.bizType = bizType;
        this.bizNoField = bizNoField;
    }

    /**
     * 本节点存证业务类型 (子类按其 chainRoles 逐角色出记录)
     */
    protected final BizType bizType() {
        return bizType;
    }


    @Override
    public String event() {
        return bizType.getEvent();
    }

    /**
     * 模板方法: 提取业务编号并委托组装, 再逐条兜底回填 bizNo (覆盖子类设置的同名字段)
     */
    @Override
    public final List<BlockEvidenceDTO> build(JSONObject payload) {
        String bizNo = payload.getStr(bizNoField);
        if (StrUtil.isEmpty(bizNo)) {
            log.warn("节点命中但负载缺业务编号字段, event : {}, bizNoField : {}", event(), bizNoField);
            return List.of();
        }
        List<BlockEvidenceDTO> records;
        try {
            records = assemble(bizNo);
        } catch (Exception e) {
            log.warn("业务单据查询失败, 跳过本次存证不阻断发送, event : {}, {} : {}", event(), bizNoField, bizNo, e);
            return List.of();
        }
        records.forEach(r -> {
            r.setBizNo(bizNo);
            r.setEvidenceState(BlockchainEnum.State.WAIT);
        });
        return records;
    }

    /**
     * 组装待上链记录
     */
    protected abstract List<BlockEvidenceDTO> assemble(String bizNo);

    /**
     * 统一记录骨架: 业务类型/归属角色账户/摘要一次成型 (bizNo 由 build 模板兜底回填)
     */
    protected final BlockEvidenceDTO newRecord(PurseEnum.User role, Long accountId, String summary) {
        BlockEvidenceDTO record = new BlockEvidenceDTO();
        record.setBizType(bizType);
        record.setAccountType(role.getCode());
        record.setAccountId(accountId);
        record.setSummary(summary);
        return record;
    }


    /**
     * 上链成功后置处理默认空实现 (无业务表冗余回写的节点不重写)
     */
    @Override
    public void onChainSuccess(BlockEvidenceDTO record) {
        // 默认无业务表回写
    }
}
