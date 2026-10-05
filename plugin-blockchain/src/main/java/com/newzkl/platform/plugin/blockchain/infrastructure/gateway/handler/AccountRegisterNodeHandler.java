package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.json.JSONObject;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * 账户注册上链节点
 *
 * <p>同一事件按 identity 细分: 1001 供应商 / 1002 渠道商上链,
 * 1000 会员与未知身份不上链(原 identity 白名单语义)</p>
 *
 * @author noah
 */
@Slf4j
@Component
public class AccountRegisterNodeHandler extends AbstractEvidenceNodeHandler {

    /**
     * 供应商存证业务类型
     */
    private static final EvidenceBizType BIZ_TYPE_SUPPLIER = EvidenceBizType.SUPPLIER_REGISTER;

    /**
     * 渠道商存证业务类型
     */
    private static final EvidenceBizType BIZ_TYPE_CHANNEL = EvidenceBizType.CHANNEL_REGISTER;

    /**
     * 负载中业务编号字段名
     */
    private static final String BIZ_NO_FIELD = "accountId";

    /**
     * 负载中身份细分字段名
     *
     * @ext 取值对应 AccountEnum.Identity 的 code (1000 会员 / 1001 供应商 / 1002 渠道商)
     */
    private static final String IDENTITY_FIELD = "identity";

    /**
     * 供应商身份码
     */
    private static final long IDENTITY_SUPPLIER = 1001L;

    /**
     * 渠道商身份码
     */
    private static final long IDENTITY_CHANNEL = 1002L;

    @Override
    public String event() {
        // 3/4 两类型共用同一注册事件, 任取其一反查
        return BIZ_TYPE_SUPPLIER.getEvent();
    }

    /**
     * 按 identity 细分组装: 命中供应商/渠道商才上链
     */
    @Override
    public Optional<BlockEvidenceDTO> build(String message, JSONObject payload) {
        Long identity = payload.getLong(IDENTITY_FIELD);
        EvidenceBizType bizType = resolveBizType(identity);
        if (bizType == null) {
            return Optional.empty();
        }
        return baseRecord(message, payload, bizType, BIZ_NO_FIELD);
    }

    /**
     * 身份码映射存证业务类型
     *
     * @param identity 身份码 (null 视为不上链)
     * @return 存证业务类型 (白名单外返回 null)
     */
    private EvidenceBizType resolveBizType(Long identity) {
        if (identity == null) {
            return null;
        }
        if (identity == IDENTITY_SUPPLIER) {
            return BIZ_TYPE_SUPPLIER;
        }
        if (identity == IDENTITY_CHANNEL) {
            return BIZ_TYPE_CHANNEL;
        }
        return null;
    }
}
