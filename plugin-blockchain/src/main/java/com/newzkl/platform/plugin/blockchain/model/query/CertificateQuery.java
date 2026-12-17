package com.newzkl.platform.plugin.blockchain.model.query;

import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum.State;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.blockchain.model.enums.CertificateType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;

/**
 * 证书查询 (管理后台分页)
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class CertificateQuery extends BizPageQuery {

    /**
     * 持有人账号id (数据权限圈定通道, 非平台按登录身份落值; 平台侧 null 查全量)
     */
    private Long accountId;

    /**
     * 证书类型 (eq 查询, null 查全部)
     */
    private CertificateType certType;

    /**
     * 审核状态 (eq 查询, null 查全部)
     */
    private State auditState;

    /**
     * 门店名称 (like 查询, 空查全部)
     */
    private String storeName;

    /**
     * 排序字段
     */
    @AllArgsConstructor
    @Getter
    public enum SortField implements QuerySupport.SortField {
        /**
         * 默认排序
         */
        DEFAULT(-1, "submit_time", "DESC");

        /** 排序编码 */
        private final Integer code;

        /** 排序字段, 多字段逗号分隔 */
        private final String field;

        /** 排序方向, 多字段逗号分隔 */
        private final String mode;
    }
}
