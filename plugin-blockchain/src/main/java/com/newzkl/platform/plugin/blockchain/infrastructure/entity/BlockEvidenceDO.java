package com.newzkl.platform.plugin.blockchain.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseIdDO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.State;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

import java.time.LocalDateTime;

/**
 * 知链存证记录
 *
 * <p>一条业务数据的存证快照, 存内容摘要 hash + 存证编号。伪存证阶段 chainTxHash 为 null,
 * 真链阶段回填链上交易 hash</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("block_evidence")
@TableIndexes({
        @TableIndex(name = "idx_group_account", type = IndexTypeEnum.NORMAL, fields = {"bizGroupNo", "accountType"}),
        @TableIndex(name = "idx_cert_no", type = IndexTypeEnum.NORMAL, fields = {"certNo"}),
})
public class BlockEvidenceDO extends BaseIdDO {

    /**
     * 存证客户端标识 (mysql/真链名)
     */
    private String clientId;

    /**
     * 存证业务类型码
     */
    private BizType bizType;

    /**
     * 存证业务编号 (订单号/商品ID/用户ID)
     */
    private String bizNo;

    /**
     * 存证业务聚合编号
     *
     * @ext 同一业务主体下全部存证节点的公共归属编号, 由各节点处理器按业务落值 (订单=平台交易单号,
     * 商品=SPU主键); 与 bizNo 的区别: bizNo=触发存证的单据编号每节点不同, 本列=聚合主体编号跨节点统一;
     * 存量记录为 null 不回填
     */
    private String bizGroupNo;

    /**
     * 展示主体快照 (组装时点的业务主体信息, 结构化 JSON)
     *
     * @ext 商品类为 JSON: name/spuId/img/title/code/tags(标签编码列表), 跑马灯读 name,
     * 核验出参解析全量; 老数据为纯名称串, 读取侧解析失败整串按名称降级; 存量记录为 null;
     * 4096 预留图片 URL 与标签列表扩展余量
     */
    @ColumnType(value = MysqlTypeConstant.VARCHAR, length = 4096)
    private String subject;

    /**
     * 存证状态码
     */
    private State evidenceState;

    /**
     * 业务发生时间 (业务单据发生时点, 存证写入时落值)
     */
    private LocalDateTime bizTime;

    /**
     * 失败重试次数
     */
    private Integer retryCount;

    /**
     * 最近一次失败原因
     */
    private String failReason;

    /**
     * 客户id (链账户表 account_id, 扣链账户次数时定位账户用)
     */
    private Long accountId;

    /**
     * 客户类型 (链账户口径 0会员 1供应商 2渠道商 3快快通渠道商)
     */
    private Integer accountType;

    /**
     * 内容摘要 hash (SHA-256 十六进制)
     */
    private String contentHash;

    /**
     * 证书编号 (证书类型存证专用)
     *
     * @ext 与 contentHash 同源 (签发时取摘要哈希落值), 通用业务节点存证为 null; 按证书编号
     * 核验走 idx_cert_no 定位记录
     */
    @ColumnType(value = MysqlTypeConstant.VARCHAR, length = 64)
    private String certNo;

    /**
     * 存证摘要 (人可读)
     */
    private String summary;

    /**
     * 门店 id (门店级统计维度, handler 按业务来源解析回填; 渠道商级/无门店语义的节点为 null)
     *
     * @ext 上链成功事件随 {@code BlockchainOnChainEvent.storeId} 透传 BI, 门店级数据集统计过滤键
     */
    private Long storeId;

    /**
     * 存证编号 CKC-{yyyyMMdd}-{雪花ID36进制} (落库时即生成, 双射唯一可反解)
     */
    private String evidenceNo;

    /**
     * 链上交易 hash (伪存证阶段为 null)
     */
    private String chainTxHash;

    /**
     * 区块高度 (上链成功链上返回, 伪存证为 null)
     */
    private Long blockHeight;

    /**
     * 存证时间
     */
    private LocalDateTime evidenceTime;
}
