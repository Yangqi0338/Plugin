package com.newzkl.platform.plugin.blockchain.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.mybatis.handler.RawJsonStringTypeHandler;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

/**
 * 供应商区块链配置 DO
 *
 * <p>一行一供应商, 上链开关整体以 JSON 存 {@code blockchain_config} 列;
 * 平台未开启的场景不受本表管控(读侧合并时剔除)</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(value = "config_supplier", autoResultMap = true)
public class ConfigSupplierDO extends BaseDO {

    /**
     * 供应商id
     * @ext 唯一索引, 一行一供应商; 并发首插撞索引由领域层 catch DuplicateKeyException 幂等转 update
     */
    @Index(type = IndexTypeEnum.UNIQUE)
    private Long supplierId;

    /**
     * 区块链上链开关配置
     * @ext JSON 形状同 BlockchainConfigVO 的开关三字段 (spuAudit/orderPay/logisticsDelivery), 不存价格
     */
    @JsonSerializable(typeHandler = RawJsonStringTypeHandler.class)
    private String blockchainConfig;
}
