package com.newzkl.platform.plugin.blockchain.infrastructure.gateway.handler;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.account.application.service.AccountService;
import com.newzkl.platform.base.biz.account.model.res.AccountAggRes;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * 账户注册上链节点
 *
 * <p>按 accountId 查账号聚合取身份: 供应商/渠道商上链, 会员与其它身份不上链
 * (原 identity 白名单语义, 数据源由负载字段改为账号单据)</p>
 *
 * @author noah
 */
@Slf4j
@Component
@RequiredArgsConstructor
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
     * 聚合查询回填的身份槽 (会员槽一并回填用于区分, 但会员本身不上链)
     */
    private static final List<AccountEnum.Identity> QUERY_IDENTITIES = List.of(
            AccountEnum.Identity.MEMBER, AccountEnum.Identity.SUPPLIER, AccountEnum.Identity.CHANNEL);

    /**
     * 账号查询服务
     */
    private final AccountService accountService;

    @Override
    public String event() {
        // 3/4 两类型共用同一注册事件, 任取其一反查
        return BIZ_TYPE_SUPPLIER.getEvent();
    }

    @Override
    protected String bizNoField() {
        return "accountId";
    }

    /**
     * 按账号身份细分组装: 命中供应商/渠道商才上链
     */
    @Override
    protected Optional<BlockEvidenceDTO> assemble(String bizNo) {
        try {
            AccountAggRes account = accountService.aggDetail(QUERY_IDENTITIES, Long.parseLong(bizNo));
            List<AccountEnum.Identity> identities = account.getIdentityList();
            if (identities == null) {
                log.warn("账号身份查询为空, 不产生存证记录, accountId : {}", bizNo);
                return Optional.empty();
            }
            EvidenceBizType bizType;
            if (identities.contains(AccountEnum.Identity.SUPPLIER)) {
                bizType = BIZ_TYPE_SUPPLIER;
            } else if (identities.contains(AccountEnum.Identity.CHANNEL)) {
                bizType = BIZ_TYPE_CHANNEL;
            } else {
                // 会员/未知身份不上链 (原白名单语义)
                return Optional.empty();
            }
            BlockEvidenceDTO record = new BlockEvidenceDTO();
            record.setBizType(bizType);
            record.setSummary(StrUtil.format("{}：{}", bizType.getDesc(),
                    StrUtil.blankToDefault(account.getRealName(), account.getNickname())));
            return Optional.of(record);
        } catch (Exception e) {
            log.warn("账号单据查询失败, 跳过本次存证不阻断发送, accountId : {}", bizNo, e);
            return Optional.empty();
        }
    }
}
