package com.newzkl.platform.plugin.blockchain.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseIdDO;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum.State;
import com.newzkl.platform.plugin.blockchain.model.enums.CertificateState;
import com.newzkl.platform.plugin.blockchain.model.enums.CertificateType;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

import java.time.LocalDateTime;

/**
 * 证书 (数字权益证书)
 *
 * <p>渠道商提交即生成证书记录, 上链信息为提交时点的门店开通信息快照 (免填表);
 * 驳回后重新提交复用同证书刷新快照; 两证书类型共用本表, 审核通过经 certificate:issued
 * 事件触发证书类型上链</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("certificate")
@TableIndexes({
        @TableIndex(name = "uk_cert_no", type = IndexTypeEnum.UNIQUE, fields = {"certNo"}),
        @TableIndex(name = "uk_account_cert", type = IndexTypeEnum.UNIQUE, fields = {"accountId", "certType"}),
        @TableIndex(name = "idx_audit_state", type = IndexTypeEnum.NORMAL, fields = {"auditState"}),
})
public class CertificateDO extends BaseIdDO {

    /**
     * 证书编号 (存证编号, 上链成功后回写; 提交时为空)
     */
    @ColumnType(value = MysqlTypeConstant.VARCHAR, length = 64)
    private String certNo;

    /**
     * 证书处理状态 (申请中覆盖审核与上链窗口, 上链成功转已持有, 审核驳回转未通过)
     */
    private CertificateState certState;

    /**
     * 持有人账号id (渠道商)
     */
    private Long accountId;

    /**
     * 持有人账号类型 (链账户口径, 固定渠道商)
     */
    private Integer accountType;

    /**
     * 证书类型
     */
    private CertificateType certType;

    /**
     * 门店分类名称 (提交时点快照)
     */
    @ColumnType(value = MysqlTypeConstant.VARCHAR, length = 64)
    private String storeCategory;

    /**
     * 门店名称 (提交时点快照)
     */
    @ColumnType(value = MysqlTypeConstant.VARCHAR, length = 128)
    private String storeName;

    /**
     * 门店地址 (提交时点快照)
     */
    @ColumnType(value = MysqlTypeConstant.VARCHAR, length = 255)
    private String storeAddress;

    /**
     * 负责人姓名 (提交时点快照)
     */
    @ColumnType(value = MysqlTypeConstant.VARCHAR, length = 64)
    private String contactPerson;

    /**
     * 联系方式 (提交时点快照)
     */
    @ColumnType(value = MysqlTypeConstant.VARCHAR, length = 32)
    private String contactPhone;

    /**
     * 审核状态 (提交即 AUDITING, 通过 SUCCESS / 驳回 FAIL, FAIL 可重新提交)
     */
    private State auditState;

    /**
     * 驳回原因
     */
    @ColumnType(value = MysqlTypeConstant.VARCHAR, length = 255)
    private String auditRefuseReason;

    /**
     * 提交时间 (重新提交刷新)
     */
    private LocalDateTime submitTime;

    /**
     * 审核时间
     */
    private LocalDateTime auditTime;

    /**
     * 审核人账号id (平台侧)
     */
    private Long auditAccountId;
}
