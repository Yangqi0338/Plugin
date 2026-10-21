package com.newzkl.platform.plugin.audit.facade.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * SPU 变更工单查询入参
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SpuWorkTableRpcQuery implements Serializable {

    /**
     * 申请人账号(供应商)
     */
    private Long accountId;

    /**
     * 构造工单查询入参
     *
     * @param accountId 申请人账号(供应商)
     * @return 工单查询入参
     */
    public static SpuWorkTableRpcQuery of(Long accountId) {
        return new SpuWorkTableRpcQuery(accountId);
    }
}
