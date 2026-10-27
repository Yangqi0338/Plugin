package com.newzkl.platform.plugin.blockchain.model.dto;

import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 存证核验历史记录 DTO
 *
 * <p>核验页「历史记录」快捷入口出参, 一条存证一行, 重复核验刷新核验时间</p>
 *
 * @author noah
 */
@Data
public class EvidenceVerifyLogDTO implements Serializable {

    /**
     * 存证编号
     */
    private String evidenceNo;

    /**
     * 存证业务类型码
     *
     * @ext 取值见 {@code EvidenceBizType} (1 商品审核通过/2 订单支付成功/3 物流发货/4 供应商注册/5 渠道商注册/7 渠道商分润结算/8 证书签发)
     */
    private EvidenceBizType bizType;

    /**
     * 最近核验时间
     */
    private LocalDateTime verifyTime;
}
