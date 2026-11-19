package com.newzkl.platform.plugin.bi.model.req.supplier;

import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 供应商视频素材统计分页请求
 */
@Data
public class SupplierVideoMaterialPageReq {

    /**
     * 当前页
     */
    @NotNull
    @Min(1)
    private Integer pageNo = 1;

    /**
     * 每页数量
     */
    @NotNull
    @Min(1)
    @Max(100)
    private Integer pageSize = 10;

    /**
     * 素材业务号
     */
    private String materialNo;

    /**
     * 素材来源
     */
    private MaterialEnum.Source source;

    /**
     * 审核状态列表
     */
    private List<AuditEnum.State> auditStateList;

    /**
     * 创建开始时间
     */
    private String createStartTime;

    /**
     * 创建结束时间
     */
    private String createEndTime;

    /**
     * 排序类型
     * @ext 当前仅支持 -1：素材主键倒序
     */
    private Integer sortType = -1;

    /**
     * 校验排序类型
     *
     * @return 是否为受支持的排序
     */
    @AssertTrue(message = "素材统计分页仅支持默认排序")
    public boolean isSortTypeValid() {
        return sortType == null || sortType == -1;
    }
}
