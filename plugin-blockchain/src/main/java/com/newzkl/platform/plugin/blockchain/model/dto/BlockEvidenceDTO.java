package com.newzkl.platform.plugin.blockchain.model.dto;

import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.State;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 知链存证记录 DTO
 *
 * @author noah
 */
@Data
public class BlockEvidenceDTO implements Serializable {

    /**
     * 记录 id
     */
    private Long id;

    /**
     * 存证客户端标识 (mysql/真链名)
     */
    private String clientId;

    /**
     * 存证业务类型码
     *
     * @ext 取值见 {@code BizType} (1 商品审核/2 订单支付/3 供应商注册/4 渠道商注册);
     * 来源事件经枚举反查
     */
    private BizType bizType;

    /**
     * 存证类型描述 (业务类型描述, 如 商品审核通过)
     *
     * @ext 列表页展示直接取用; DB 直查路径落 null 由 bizType 派生, 缓存命中重建路径显式落值兜底
     */
    private String bizTypeDesc;

    /**
     * 取存证类型描述 (bizType 派生优先, 显式落值兜底)
     */
    public String getBizTypeDesc() {
        return bizTypeDesc != null ? bizTypeDesc : (bizType == null ? null : bizType.getDesc());
    }

    /**
     * 存证业务编号 (spuId/订单号/accountId)
     */
    private String bizNo;

    /**
     * 存证业务聚合编号
     *
     * @ext 同一业务主体下全部存证节点的公共归属编号 (订单=平台交易单号, 商品=SPU主键),
     * 语义见 {@code BlockEvidenceDO#bizGroupNo}; 存量记录为 null
     */
    private String bizGroupNo;

    /**
     * 展示主体快照 (组装时点的业务主体信息, 结构化 JSON)
     *
     * @ext 商品类为 JSON: name/spuId/img/title/code/tags(标签编码列表), 跑马灯读 name,
     * 核验出参解析全量; 老数据为纯名称串, 读取侧解析失败整串按名称降级; 存量记录为 null
     */
    private String subject;

    /**
     * 存证状态码
     *
     * @ext 取值见 {@code State} (1 待上链/2 上链中/3 已上链/4 存证失败/5 已核验)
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
     * @ext 与 contentHash 同源 (签发时取摘要哈希落值), 通用业务节点存证为 null
     */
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
     * 存证编号 CKC-{yyyyMMdd}-{雪花ID36进制} (生成后唯一可反解)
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

    /**
     * 链名称 (按存证介质静态映射)
     */
    private String chainName;
}
