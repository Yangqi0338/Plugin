package com.newzkl.platform.plugin.blockchain.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 存证内容 hash 核验入参
 *
 * @author KC
 */
@Data
public class EvidenceVerifyRpcQuery implements Serializable {

    /**
     * 存证编号
     */
    private String evidenceNo;

    /**
     * 待核验内容 hash
     */
    private String contentHash;

    /**
     * 按存证编号与待核验 hash 构造核验入参
     *
     * @param evidenceNo  存证编号
     * @param contentHash 待核验内容 hash
     * @return 核验入参
     */
    public static EvidenceVerifyRpcQuery of(String evidenceNo, String contentHash) {
        EvidenceVerifyRpcQuery query = new EvidenceVerifyRpcQuery();
        query.setEvidenceNo(evidenceNo);
        query.setContentHash(contentHash);
        return query;
    }
}
