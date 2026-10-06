package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.newzkl.platform.plugin.blockchain.domain.adapt.handler.EvidenceNodeHandler;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;

/**
 * 上链节点 handler 模板基类
 *
 * <p>{@link #build} 为 final 模板方法: 提取业务编号 → 委托 {@link #assemble} 子类组装
 * → 基类兜底回填 bizNo。子类按业务编号自行查业务单据组装上链信息(bizType/summary),
 * 查询为空/异常的降级语义由子类按节点语义把握(展示性信息缺失不阻断上链,
 * 决定是否存证的过滤性信息缺失应返回 empty 不产生脏记录)</p>
 *
 * @author noah
 */
@Slf4j
public abstract class AbstractEvidenceNodeHandler implements EvidenceNodeHandler {

    /**
     * 模板方法: 提取业务编号并委托子类组装, 再兜底回填 bizNo
     *
     * <p>子类 assemble 产出记录后, bizNo 由本方法统一回填, 子类设置的同名字段被覆盖;
     * 过滤场景(身份白名单外等)返回 empty 不产生脏记录</p>
     */
    @Override
    public final Optional<BlockEvidenceDTO> build(JSONObject payload) {
        String bizNo = payload.getStr(bizNoField());
        if (StrUtil.isEmpty(bizNo)) {
            log.warn("节点命中但负载缺业务编号字段, event : {}, bizNoField : {}", event(), bizNoField());
            return Optional.empty();
        }
        Optional<BlockEvidenceDTO> record = assemble(bizNo);
        record.ifPresent(r -> r.setBizNo(bizNo));
        return record;
    }

    /**
     * 声明负载中业务编号字段名
     *
     * @return 业务编号字段名 (如 spuId/orderId/accountId)
     */
    protected abstract String bizNoField();

    /**
     * 子类组装待上链记录
     *
     * <p>职责: 按业务编号查业务单据, 组装 bizType 与 summary 等上链信息;
     * 决定是否存证的过滤场景(如账号注册身份白名单外)返回 empty, 不产生脏记录</p>
     *
     * @param bizNo 业务编号 (基类已提取并校验非空)
     * @return 待上链记录 (过滤场景返回 empty)
     */
    protected abstract Optional<BlockEvidenceDTO> assemble(String bizNo);
}
