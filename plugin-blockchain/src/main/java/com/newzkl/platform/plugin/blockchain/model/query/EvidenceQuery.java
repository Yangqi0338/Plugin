package com.newzkl.platform.plugin.blockchain.model.query;

import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.State;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.List;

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
    private State evidenceState;

    /**
     * 排除状态 (!= 查询; 控制台分页排除 WAIT 即「上链中及以后」, 新增状态自动包含)
     */
    private State excludeState;

    /**
     * 业务类型集合 (in 查询; 门店 tab 商品/订单子页签按场景过滤, 空集合不拼条件)
     */
    private List<BizType> bizTypeList;

    /**
     * 门店 id (eq 查询; BI 数据资源中心按门店过滤, 空不拼条件)
     */
    private Long storeId;

    /**
     * 关键字 (summary 与 evidenceNo 双列 like or 模糊; 商品名称/订单号命中摘要, 上链编码命中存证编号)
     */
    private String keyword;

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
