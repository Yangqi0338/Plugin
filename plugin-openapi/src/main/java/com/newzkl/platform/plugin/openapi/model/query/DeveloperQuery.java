package com.newzkl.platform.plugin.openapi.model.query;

import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;
import lombok.Getter;
import lombok.AllArgsConstructor;
import java.util.List;

import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
/**
* 开发者
* @author fang
*/
@Data
public class DeveloperQuery extends PageQuery {

    /**
     * ID
     */
    private Long id;
    /**
     * ID集合
     */
    private List<Long> idList;
    /**
     * 开发者appId
     */
    private String appId;
    /**
     * 账号ID
     */
    private Long accountId;

    /**
     * 排序字段
     */
    @AllArgsConstructor
    @Getter
    public enum SortField implements QuerySupport.SortField {
        /**
         * 默认排序
         */
        DEFAULT(-1, "create_time", "DESC");

        /** 排序编码 */
        private final Integer code;

        /** 排序字段, 多字段逗号分隔 */
        private final String field;

        /** 排序方向, 多字段逗号分隔 */
        private final String mode;
    }
}
