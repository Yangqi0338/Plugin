package com.newzkl.platform.plugin.blockchain.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.facade.PurseFacade;
import com.newzkl.platform.base.biz.finance.facade.model.PurseAlterRpcReq;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.blockchain.domain.adapt.api.ChainAccountApi;
import com.newzkl.platform.plugin.blockchain.model.enums.DeductResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * {@code ChainAccountApi} 的跨域实现
 *
 * <p>经 {@link PurseFacade} 调 biz-finance 钱包能力, 科目与动账类型口径只在此收敛:
 * 预扣=上链扣次数, 返还=上链失败返还。次数按 1 分槽位 = 1 次存储 (对齐算力科目口径)。
 * Base 当前为单体, facade 实现与本类同上下文, 直接按接口注入即可; 将来拆服务时改为远程
 * consumer, 本类与领域层零改动</p>
 */
@Slf4j
@Component("chainAccountApi")
public class ChainAccountApiImpl implements ChainAccountApi {

    /**
     * 链账户钱包科目
     */
    private static final PurseEnum.Type PURSE_TYPE = PurseEnum.Type.BLOCK_CHAIN;

    @RpcReference
    private PurseFacade purseFacade;

    @Override
    public DeductResult deductTimes(Long accountId, Integer accountType, Integer count, String bizNo, String remark) {
        PurseAlterRpcReq req = buildReq(accountId, accountType, count, bizNo, remark, PurseEnum.AlterType.BLOCKCHAIN_DEDUCT);
        if (req == null) {
            return DeductResult.INSUFFICIENT;
        }
        try {
            purseFacade.purseDeduct(req);
            return DeductResult.SUCCESS;
        } catch (BusinessException | PlatformException e) {
            // 余额不足走通用 BusinessException (条件更新命中 0 行), 显式拒绝走 PlatformException: 均明确未扣到
            log.info("链账户预扣次数失败, accountId : {}, accountType : {}, count : {}, bizNo : {}",
                    accountId, accountType, count, bizNo);
            return DeductResult.INSUFFICIENT;
        } catch (Exception e) {
            // 动账结果未知: 是否已扣次数无法确定, 必须对账确认, 禁止换号重试(绕开财务域按 bizNo 查重有重复扣减风险)
            log.error("链账户预扣次数动账结果未知, 需对账确认, accountId : {}, bizNo : {}", accountId, bizNo, e);
            return DeductResult.UNKNOWN;
        }
    }

    @Override
    public void refundTimes(Long accountId, Integer accountType, Integer count, String bizNo, String remark) {
        PurseAlterRpcReq req = buildReq(accountId, accountType, count, bizNo, remark, PurseEnum.AlterType.BLOCKCHAIN_REFUND);
        if (req == null) {
            return;
        }
        try {
            purseFacade.purseRefund(req);
        } catch (Exception e) {
            // 返还失败不抛错不阻断失败流程, 记 ERROR 由对账兜底
            log.error("链账户预扣次数返还失败, 需人工核对, accountId : {}, bizNo : {}", accountId, bizNo, e);
        }
    }

    /**
     * 组装财务域动账入参
     *
     * @param accountId   账号ID
     * @param accountType 客户类型 (链账户口径)
     * @param count       次数 (按 1 分槽位 = 1 次折算金额)
     * @param bizNo       业务单号
     * @param remark      备注
     * @param alterType   动账语义类型
     * @return 动账入参; 客户类型未知时返回 null (无法定位钱包身份, 调用方按扣减失败处理)
     */
    private PurseAlterRpcReq buildReq(Long accountId, Integer accountType, Integer count,
                                      String bizNo, String remark, PurseEnum.AlterType alterType) {
        PurseEnum.User user = PurseEnum.User.getByCode(accountType);
        if (user == null) {
            log.error("链账户客户类型未知, 无法定位钱包身份, accountId : {}, accountType : {}", accountId, accountType);
            return null;
        }
        PurseAlterRpcReq req = new PurseAlterRpcReq();
        req.setAccountId(accountId);
        req.setIdentity(user.getIdentity());
        req.setPurseType(PURSE_TYPE);
        req.setAmount(Money.of(count));
        req.setAlterType(alterType);
        req.setBizNo(bizNo);
        req.setRemark(remark);
        return req;
    }
}
