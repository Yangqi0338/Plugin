package com.newzkl.platform.plugin.blockchain.model.event;

import com.newzkl.platform.plugin.blockchain.model.enums.CertificateType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 证书签发事件 (certificate:issued, 审核通过触发证书类型上链)
 *
 * <p>链上证书编号不随事件携带: 由发送侧钩子按存证摘要哈希统一落 cert_no, 与 contentHash 同源</p>
 *
 * @author noah
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class CertificateIssuedEvent implements Serializable {

    /**
     * 证书 id (存证业务编号, handler 回查证书组装快照)
     */
    private Long certId;

    /**
     * 证书类型
     */
    private CertificateType certType;

    /**
     * 业务发生时间 (签发时刻)
     */
    private LocalDateTime occurredAt;
}
