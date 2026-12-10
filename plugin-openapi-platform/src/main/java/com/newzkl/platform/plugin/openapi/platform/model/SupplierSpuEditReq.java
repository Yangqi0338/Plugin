package com.newzkl.platform.plugin.openapi.platform.model;

import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 供应商商品修改同步请求
 *
 * @author KC
 */
@Data
public class SupplierSpuEditReq implements Serializable {

    /**
     * 供应商账号 ID
     */
    private Long supplierId;

    /**
     * SPU ID
     */
    private Long spuId;

    /**
     * 工单操作目标
     */
    private SpuEnum.OperateTarget operateTarget;

    /**
     * 工单操作类型
     */
    private SpuEnum.OperateType operateType;

    /**
     * 已生效的商品数据
     */
    private SpuDTO spu;
}
