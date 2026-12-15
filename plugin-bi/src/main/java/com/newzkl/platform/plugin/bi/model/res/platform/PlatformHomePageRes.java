package com.newzkl.platform.plugin.bi.model.res.platform;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 平台数字底座首页(数据汇聚中心)总览
 *
 * <p>页面全量指标一次下发, 全平台级不按主体过滤, 所有用户同一时刻数值一致;
 * 口径未定义或依赖未落地的字段保持 null, 见各字段 {@code @ext} 的 TODO 标注</p>
 */
@Data
public class PlatformHomePageRes implements Serializable {

    /**
     * 接入经营主体数(家)
     *
     * @ext 供应商 + 数字中台账号 + MMT 账号 + 门店, BI 主体宽表累计, 四类相加不去重
     */
    private Long participantCount;

    /**
     * 汇聚业务记录数(条)
     *
     * @ext 成功上链记录 + AI 创作记录; 行为存证落地后并入
     */
    private Long aggregateRecordCount;

    /**
     * 成功存证事件数(笔)
     *
     * @ext 成功上链记录合计
     */
    private Long evidenceCount;

    /**
     * 近30日存证确认率
     *
     * @ext TODO 口径未定义(每日跑批一个数据, 区间后可配置), 先置 null;
     * 临时可用总体核验通过率(见 /bi/platform/evidence 的 verifyPassRate)顶位
     */
    private BigDecimal confirmRate;

    /**
     * 数字门店开通数(家)
     *
     * @ext 下门店数合计, BI 主体宽表门店主体累计
     */
    private Long storeOpenCount;

    /**
     * 门店所有权开通数(份)
     *
     * @ext TODO 数字门店持有授权证书数, 依赖证书体系(certificate:issued)落地, 先置 null
     */
    private Long storeOwnershipOpenCount;

    /**
     * 数据资源持有权开通数(条)
     *
     * @ext TODO 数据资源持有权证书数, 依赖证书体系落地, 先置 null
     */
    private Long dataResourceOpenCount;

    /**
     * 订单与支付记录数(条)
     *
     * @ext 成功上链记录中支付 + 确认收货 + 结算三类之和
     */
    private Long orderPayCount;

    /**
     * 商品与内容记录数(项)
     *
     * @ext 成功上链记录中商品审核通过一类之和
     */
    private Long goodsContentCount;

    /**
     * 物流与履约记录数(条)
     *
     * @ext 成功上链记录中物流发货 + 物流签收两类之和
     */
    private Long logisticsCount;

    /**
     * AI 创作记录数(次)
     *
     * @ext AI 生成调用累计(生图 + 生视频), 标题不计入
     */
    private Long aiCreationCount;

    /**
     * 行为与可信服务记录数(条)
     *
     * @ext TODO 行为存证(浏览/下单/评价等数据集明细)未落地, 先置 null
     */
    private Long behaviorEvidenceCount;

    /**
     * 多源接入数
     *
     * @ext 与接入经营主体同口径(口径表 #16), 取 participantCount 同值
     */
    private Long multiSourceCount;

    /**
     * 数据治理记录数(万条)
     *
     * @ext TODO 口径未定义(配置项规则), 先置 null
     */
    private Long governanceCount;

    /**
     * 证书数据(份)
     *
     * @ext 数字证书合计 = 数字门店持有权证书 + 数据资源持有权证书(口径表 #15),
     * 即门店所有权开通 + 数据资源持有权开通之和; 两源均未落地时保持 null
     */
    private Long certDataCount;

    /**
     * 链上核验次数(次)
     *
     * @ext 实际核验次数合计
     */
    private Long verifyCount;
}
