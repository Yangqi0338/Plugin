package com.newzkl.platform.plugin.blockchain.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 存证状态查询入参
 *
 * @author KC
 */
@Data
public class EvidenceRpcQuery implements Serializable {

    /**
     * 存证编号
     */
    private String evidenceNo;

    /**
     * 按存证编号构造查询入参
     *
     * @param evidenceNo 存证编号
     * @return 查询入参
     */
    public static EvidenceRpcQuery of(String evidenceNo) {
        EvidenceRpcQuery query = new EvidenceRpcQuery();
        query.setEvidenceNo(evidenceNo);
        return query;
    }
}
