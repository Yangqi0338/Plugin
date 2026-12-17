package com.newzkl.platform.plugin.bi.model.res.platform;

import com.newzkl.platform.plugin.bi.model.res.admin.EvidenceTypeItemRes;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 全平台可信存证网络总览(平台级数字, 与门店无关)
 *
 * <p>与 /bi/admin 区块链接口同源(复用平台存证统计领域), 平台级不按主体过滤</p>
 */
@Data
public class PlatformEvidenceRes implements Serializable {

    /**
     * 业务存证总数(笔)
     */
    private Long totalEvidenceCount;

    /**
     * 存证对象数(笔)
     *
     * @ext 依赖 B1(存证对象去重数据任务), 未就绪恒为 null
     */
    private Long evidenceObjectCount;

    /**
     * 存证类型分布
     *
     * @ext 六类存证类型计数与占比, 按数量降序
     */
    private List<EvidenceTypeItemRes> evidenceTypeList;

    /**
     * 数字门店开通数
     *
     * @ext BI 主体宽表门店主体(participant_type=4)累计
     */
    private Long storeOpenCount;

    /**
     * 门店所有权开通数
     *
     * @ext 平台无对应业务动作与数据源(见 findings F6), 恒为 null
     */
    private Long storeOwnershipOpenCount;

    /**
     * 数据资源持有权开通数
     *
     * @ext 平台无对应业务动作与数据源(见 findings F6), 恒为 null
     */
    private Long dataResourceOpenCount;

    /**
     * 证书类存证数
     */
    private Long certIssueCount;

    /**
     * 证书分类分布
     *
     * @ext 依赖 B2(证书分类数据任务, certificate:issued 负载补类型), 未就绪恒为 null
     */
    private List<EvidenceTypeItemRes> certTypeList;

    /**
     * 凭证确权数(核验次数)
     */
    private Long verifyCount;

    /**
     * 总体核验通过率
     *
     * @ext 单位 %, 保留 2 位小数
     */
    private BigDecimal verifyPassRate;

    /**
     * 接入经营主体数(家)
     *
     * @ext 供应商 + 数字中台账号(ADMIN) + MMT 账号(MMT_CHANNEL) + 门店, 四类相加不去重
     */
    private Long participantCount;

    /**
     * 汇聚业务记录数(条)
     *
     * @ext 成功上链记录 + AI 创作记录, 行为存证未落地不计入
     */
    private Long aggregateRecordCount;

    /**
     * 订单与支付记录数(条)
     *
     * @ext 成功上链记录中支付 + 确认收货 + 结算三类之和, 下单与售后再链节点未落地
     */
    private Long orderPayCount;

    /**
     * 商品与内容记录数(条)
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
     * 会员与消费数(单)
     *
     * @ext 会员总数 + 支付成功支付单总数
     */
    private Long memberConsumeCount;

    /**
     * AI 创作记录数(条)
     *
     * @ext ai_task 生图+生视频全量计数, 标题生成不落库不计入
     */
    private Long aiCreationCount;
}
