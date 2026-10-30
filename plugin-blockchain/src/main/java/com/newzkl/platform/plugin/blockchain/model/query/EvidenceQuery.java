package com.newzkl.platform.plugin.blockchain.model.query;

import com.newzkl.platform.base.common.core.model.enums.EvidenceStateEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;

/**
 * 存证记录查询
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class EvidenceQuery extends BizPageQuery {

    /**
     * 客户类型 (数据权限圈定, 非平台按登录身份换算链账户口径)
     */
    private Integer accountType;

    /**
     * 存证状态 (eq 查询; CAS 守卫/单状态查询用)
     */
    private EvidenceStateEnum evidenceState;

    /**
     * 排除状态 (!= 查询; 控制台分页排除 WAIT 即「上链中及以后」, 新增状态自动包含)
     */
    private EvidenceStateEnum excludeState;

    /**
     * 排序字段
     */
    @AllArgsConstructor
    @Getter
    public enum SortField implements QuerySupport.SortField {
        /**
         * 默认排序
         */
        DEFAULT(-1, "evidence_time", "DESC");

        /** 排序编码 */
        private final Integer code;

        /** 排序字段, 多字段逗号分隔 */
        private final String field;

        /** 排序方向, 多字段逗号分隔 */
        private final String mode;
    }
}
