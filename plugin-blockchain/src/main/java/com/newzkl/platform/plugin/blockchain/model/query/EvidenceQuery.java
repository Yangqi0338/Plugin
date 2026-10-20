package com.newzkl.platform.plugin.blockchain.model.query;

import com.newzkl.platform.base.common.core.model.enums.EvidenceStateEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import lombok.Data;
import lombok.EqualsAndHashCode;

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
}
