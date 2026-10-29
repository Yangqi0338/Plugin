package com.newzkl.platform.plugin.blockchain.model.query;

import com.newzkl.platform.base.common.core.model.enums.EvidenceStateEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import lombok.Data;
import lombok.Getter;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;

import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
/**
 * 存证记录查询
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class EvidenceQuery extends BizPageQuery {

    /**
     * 存证业务类型码
     */
    private EvidenceBizType bizType;

    /**
     * 存证业务编号
     */
    private String bizNo;

    /**
     * 存证编号
     */
    private String evidenceNo;

    /**
     * 存证状态码
     */
    private EvidenceStateEnum evidenceState;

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
