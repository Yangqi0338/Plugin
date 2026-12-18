package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.plugin.bi.domain.adapt.api.DatasetEvidenceApi;
import com.newzkl.platform.plugin.bi.domain.service.AdminStatDomain;
import com.newzkl.platform.plugin.bi.domain.service.BiStatSumDomain;
import com.newzkl.platform.plugin.bi.domain.service.BlockchainStatDomain;
import com.newzkl.platform.plugin.bi.domain.service.PlatformEvidenceStatDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.OverviewDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.StoreDatasetDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.admin.ParticipantTypeDO;
import com.newzkl.platform.plugin.bi.model.enums.BiStatRange;
import com.newzkl.platform.plugin.bi.model.enums.BiParticipantType;
import com.newzkl.platform.plugin.bi.model.query.AiOverviewQuery;
import com.newzkl.platform.plugin.bi.model.res.admin.AiOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.AiTodayCallCountRes;
import com.newzkl.platform.plugin.bi.model.res.admin.BlockchainOverviewRes;
import com.newzkl.platform.plugin.bi.model.res.admin.EvidenceDataStatRes;
import com.newzkl.platform.plugin.bi.model.res.admin.EvidenceTypeItemRes;
import com.newzkl.platform.plugin.bi.model.res.admin.VerifyQueryStatRes;
import com.newzkl.platform.plugin.bi.model.res.platform.AiWorkbenchLandingRes;
import com.newzkl.platform.plugin.bi.model.res.platform.PlatformEvidenceRes;
import com.newzkl.platform.plugin.bi.model.res.platform.PlatformHomePageRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 平台可信存证网络统计领域实现(平台级)
 *
 * <p>存证类指标复用平台存证统计领域(与 /bi/admin 同源);
 * 主体/门店/会员消费/AI 创作类全部取自 BI 宽表累计({@link BiStatSumDomain} TOTAL 口径), 不直查业务库</p>
 */
@Service
@RequiredArgsConstructor
public class PlatformEvidenceStatDomainImpl implements PlatformEvidenceStatDomain {

    /** 订单与支付口径: 支付 + 确认收货 + 结算(下单与售后再链节点未落地) */
    private static final Set<BlockchainEnum.BizType> ORDER_PAY_TYPES = Set.of(
            BlockchainEnum.BizType.ORDER_PAY,
            BlockchainEnum.BizType.ORDER_RECEIVE,
            BlockchainEnum.BizType.ORDER_SETTLE);

    /** 物流与履约口径: 发货 + 签收 */
    private static final Set<BlockchainEnum.BizType> LOGISTICS_TYPES = Set.of(
            BlockchainEnum.BizType.LOGISTICS_DELIVERY,
            BlockchainEnum.BizType.LOGISTICS_SIGNED);

    private final BlockchainStatDomain blockchainStatDomain;
    private final BiStatSumDomain biStatSumDomain;
    private final AdminStatDomain adminStatDomain;
    private final DatasetEvidenceApi datasetEvidenceApi;

    /**
     * 平台总览聚合(内部方法)
     *
     * <p>数字底座首页 {@code homePage()} 复用本聚合作为真实数据源; 不再对外暴露端点</p>
     *
     * @return 平台存证指标
     */
    public PlatformEvidenceRes platformEvidence() {
        PlatformEvidenceRes res = new PlatformEvidenceRes();
        BlockchainOverviewRes overview = blockchainStatDomain.overview();
        EvidenceDataStatRes dataStat = blockchainStatDomain.evidenceStatistics();
        VerifyQueryStatRes verifyStat = blockchainStatDomain.verifyStatistics();
        res.setTotalEvidenceCount(overview.getTotalEvidenceCount());
        res.setEvidenceTypeList(dataStat.getTypeDistribution());
        res.setStoreOpenCount(storeOpenCount());
        res.setCertIssueCount(overview.getTotalCertCount());
        res.setVerifyCount(overview.getTotalVerifyCount());
        res.setVerifyPassRate(verifyStat.getTotalPassRate());

        Map<BlockchainEnum.BizType, Long> typeCountMap = typeCountMap(dataStat.getTypeDistribution());
        long aiCreationCount = aiCreationCount();
        res.setParticipantCount(participantCount());
        long totalEvidenceCount = res.getTotalEvidenceCount() == null ? 0L : res.getTotalEvidenceCount();
        res.setAggregateRecordCount(totalEvidenceCount + aiCreationCount);
        res.setOrderPayCount(sumTypes(typeCountMap, ORDER_PAY_TYPES));
        res.setGoodsContentCount(sumTypes(typeCountMap, Set.of(BlockchainEnum.BizType.GOODS_AUDIT)));
        res.setLogisticsCount(sumTypes(typeCountMap, LOGISTICS_TYPES));
        res.setMemberConsumeCount(memberConsumeCount());
        res.setAiCreationCount(aiCreationCount);
        // evidenceObjectCount 依赖 B1(存证对象去重), certTypeList 依赖 B2(证书分类),
        // storeOwnershipOpenCount/dataResourceOpenCount 平台无对应数据源(findings F6), 均保持 null
        return res;
    }

    /** 数字底座首页(数据汇聚中心): 复用平台总览聚合, 口径未定义/依赖未落地字段置 null(见 Res TODO) */
    @Override
    public PlatformHomePageRes homePage() {
        PlatformEvidenceRes evidence = platformEvidence();
        PlatformHomePageRes res = new PlatformHomePageRes();
        res.setParticipantCount(evidence.getParticipantCount());
        res.setAggregateRecordCount(evidence.getAggregateRecordCount());
        res.setEvidenceCount(evidence.getTotalEvidenceCount());
        // TODO 近30日存证确认率: 口径未定义(每日跑批可配置), 待口径签署后补跑批任务
        res.setConfirmRate(null);
        res.setStoreOpenCount(evidence.getStoreOpenCount());
        // TODO 门店所有权/数据资源持有权: 依赖证书体系(certificate:issued)落地后接存证类型统计
        res.setStoreOwnershipOpenCount(null);
        res.setDataResourceOpenCount(null);
        // 证书数据 = 数字门店持有权证书 + 数据资源持有权证书(口径表 #15), 双源未落地时保持 null
        res.setCertDataCount(sumNullable(evidence.getStoreOwnershipOpenCount(), evidence.getDataResourceOpenCount()));
        res.setOrderPayCount(evidence.getOrderPayCount());
        res.setGoodsContentCount(evidence.getGoodsContentCount());
        res.setLogisticsCount(evidence.getLogisticsCount());
        res.setAiCreationCount(evidence.getAiCreationCount());
        // TODO 行为与可信: 行为存证(浏览/下单/评价)上链落地后并入汇聚业务记录并单独计数
        res.setBehaviorEvidenceCount(null);
        // 多源接入: 与接入经营主体同口径(口径表 #16)
        res.setMultiSourceCount(evidence.getParticipantCount());
        // TODO 数据治理: 口径未定义(配置项规则), 待口径签署后接入
        res.setGovernanceCount(null);
        // 链上核验 = 实际核验次数(口径表 #18), 演示增量经展示策略 ONCHAIN_VERIFY 项叠加
        res.setVerifyCount(evidence.getVerifyCount());
        return res;
    }

    /** AI 工作台落地页统计: 三卡片指标直取宽表/存证总览, 非登录开放, 不按主体过滤 */
    @Override
    public AiWorkbenchLandingRes aiWorkbenchLanding() {
        AiWorkbenchLandingRes res = new AiWorkbenchLandingRes();
        res.setSupplierCount(supplierCount());
        res.setEvidenceCount(evidenceCount());
        res.setTodayAiCount(todayAiCount());
        res.setDataAssetCount(datasetRecordCount());
        res.setBlockHeight(datasetEvidenceApi.latestBlockHeight());
        return res;
    }

    /**
     * 两值可空求和
     *
     * @param first  求和值, 可为 null
     * @param second 求和值, 可为 null
     * @return 双方均 null 返回 null, 否则 null 按 0 求和
     */
    private Long sumNullable(Long first, Long second) {
        if (first == null && second == null) {
            return null;
        }
        return (first == null ? 0L : first) + (second == null ? 0L : second);
    }

    /**
     * 接入经营主体数(BI 主体宽表累计)
     *
     * <p>供应商/数字中台/MMT/门店四类行 participant_count 全量合计, 不去重</p>
     *
     * @return 主体合计, 无数据返回 0
     */
    private long participantCount() {
        QuerySupport query = new QuerySupport();
        query.addSumField("participant_count");
        BizCountMap countMap = biStatSumDomain.sum(ParticipantTypeDO.class, (Long) null, BiStatRange.TOTAL, query);
        ParticipantTypeDO participant = countMap == null ? null : CollUtil.getFirst(countMap.toList(ParticipantTypeDO.class));
        return participant == null || participant.getParticipantCount() == null ? 0L : participant.getParticipantCount();
    }

    /**
     * 数字门店开通数(BI 主体宽表门店主体累计)
     *
     * @return 门店主体数, 无数据返回 0
     */
    private long storeOpenCount() {
        QuerySupport query = new QuerySupport();
        query.addSumField("participant_count");
        Map<String, Object> dimFilters = Map.of("participant_type", BiParticipantType.STORE.getCode());
        BizCountMap countMap = biStatSumDomain.sum(ParticipantTypeDO.class, dimFilters, BiStatRange.TOTAL, query);
        ParticipantTypeDO participant = countMap == null ? null : CollUtil.getFirst(countMap.toList(ParticipantTypeDO.class));
        return participant == null || participant.getParticipantCount() == null ? 0L : participant.getParticipantCount();
    }

    /**
     * 入驻供应商数(BI 主体宽表供应商主体累计)
     *
     * @return 供应商主体数, 无数据返回 0
     */
    private long supplierCount() {
        QuerySupport query = new QuerySupport();
        query.addSumField("participant_count");
        Map<String, Object> dimFilters = Map.of("participant_type", BiParticipantType.SUPPLIER.getCode());
        BizCountMap countMap = biStatSumDomain.sum(ParticipantTypeDO.class, dimFilters, BiStatRange.TOTAL, query);
        ParticipantTypeDO participant = countMap == null ? null : CollUtil.getFirst(countMap.toList(ParticipantTypeDO.class));
        return participant == null || participant.getParticipantCount() == null ? 0L : participant.getParticipantCount();
    }

    /**
     * 数据资产登记数(6 大数据集记录合计, 全平台口径)
     *
     * <p>数据集宽表累计记录数 TOTAL 口径, 实时+日表合并求和</p>
     *
     * @return 数据集记录合计, 无数据返回 0
     */
    private long datasetRecordCount() {
        QuerySupport query = new QuerySupport();
        query.addSumField("record_count");
        BizCountMap countMap = biStatSumDomain.sum(StoreDatasetDO.class, (Long) null, BiStatRange.TOTAL, query);
        StoreDatasetDO row = countMap == null ? null : CollUtil.getFirst(countMap.toList(StoreDatasetDO.class));
        return row == null || row.getRecordCount() == null ? 0L : row.getRecordCount().longValue();
    }

    /**
     * 链上存证数(成功存证事件条数, 存证总览累计)
     *
     * @return 存证条数, 无数据返回 0
     */
    private long evidenceCount() {
        BlockchainOverviewRes overview = blockchainStatDomain.overview();
        return overview == null || overview.getTotalEvidenceCount() == null ? 0L : overview.getTotalEvidenceCount();
    }

    /**
     * 今日 AI 生成次数(BI AI 概览宽表当日调用合计)
     *
     * @return 当日调用次数, 无数据返回 0
     */
    private long todayAiCount() {
        AiTodayCallCountRes today = adminStatDomain.todayCallCount(new AiOverviewQuery());
        return today == null || today.getCallCount() == null ? 0L : today.getCallCount();
    }


    /**
     * 会员与消费数(BI 概览宽表累计)
     *
     * <p>member_count(会员总数) + pay_order_count(支付成功支付单数), 两字段合计</p>
     *
     * @return 会员与消费合计, 无数据返回 0
     */
    private long memberConsumeCount() {
        QuerySupport query = new QuerySupport();
        query.addSumField("member_count", "pay_order_count");
        BizCountMap countMap = biStatSumDomain.sum(OverviewDO.class, (Long) null, BiStatRange.TOTAL, query);
        OverviewDO overview = countMap == null ? null : CollUtil.getFirst(countMap.toList(OverviewDO.class));
        long memberCount = overview == null || overview.getMemberCount() == null ? 0L : overview.getMemberCount();
        long payOrderCount = overview == null || overview.getPayOrderCount() == null ? 0L : overview.getPayOrderCount();
        return memberCount + payOrderCount;
    }

    /**
     * AI 创作记录数(BI AI 概览宽表累计)
     *
     * <p>复用 AI 概览的 call_count 累计(任务创建 +1), 标题生成不计入(AiEventDomain 按场景过滤)</p>
     *
     * @return 调用次数累计, 无数据返回 0
     */
    private long aiCreationCount() {
        AiOverviewRes aiOverview = adminStatDomain.aiOverview(new AiOverviewQuery());
        return aiOverview == null || aiOverview.getCallCount() == null ? 0L : aiOverview.getCallCount();
    }

    /**
     * 类型分布转计数映射
     *
     * @param typeList 存证类型分布, 空分布返回空映射
     * @return 类型 -> 记录数
     */
    private Map<BlockchainEnum.BizType, Long> typeCountMap(List<EvidenceTypeItemRes> typeList) {
        Map<BlockchainEnum.BizType, Long> map = new EnumMap<>(BlockchainEnum.BizType.class);
        if (typeList == null) {
            return map;
        }
        for (EvidenceTypeItemRes item : typeList) {
            if (item.getType() != null && item.getCount() != null) {
                map.put(item.getType(), item.getCount());
            }
        }
        return map;
    }

    /**
     * 按口径类型集合求和
     *
     * @param typeCountMap 类型计数映射
     * @param types        口径命中的存证类型
     * @return 类型合计, 缺失类型按 0
     */
    private long sumTypes(Map<BlockchainEnum.BizType, Long> typeCountMap, Set<BlockchainEnum.BizType> types) {
        return types.stream().mapToLong(type -> typeCountMap.getOrDefault(type, 0L)).sum();
    }
}
