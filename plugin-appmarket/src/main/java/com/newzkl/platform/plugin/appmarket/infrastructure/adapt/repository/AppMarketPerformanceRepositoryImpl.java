package com.newzkl.platform.plugin.appmarket.infrastructure.adapt.repository;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.appmarket.domain.adapt.repository.AppMarketPerformanceRepository;
import com.newzkl.platform.plugin.appmarket.infrastructure.dao.AppMarketPerformanceRecordDAO;
import com.newzkl.platform.plugin.appmarket.infrastructure.entity.AppMarketPerformanceRecordDO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketPerformanceDTO;
import com.newzkl.platform.plugin.appmarket.model.dto.AppMarketPerformanceSummaryDTO;
import com.newzkl.platform.plugin.appmarket.model.enums.AppMarketEnum;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketPerformanceAccountQuery;
import com.newzkl.platform.plugin.appmarket.model.query.AppMarketPerformanceSummaryQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 应用市场业绩记录仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class AppMarketPerformanceRepositoryImpl extends RepositorySupport implements AppMarketPerformanceRepository {

    private final AppMarketPerformanceRecordDAO appMarketPerformanceRecordDAO;

    /**
     * 判断业绩记录是否已存在
     *
     * @param eventId 业务事件号
     * @param appId 应用ID
     * @param perfType 业绩类型
     * @param benefitAccountId 业绩归属人
     * @param source 业绩来源
     * @return 已存在返回 true
     */
    @Override
    public boolean exists(String eventId, Long appId, AppMarketEnum.PerformanceType perfType,
                          Long benefitAccountId, AppMarketEnum.PerformanceSource source) {
        Long count = appMarketPerformanceRecordDAO.selectCount(new LambdaQueryWrapper<AppMarketPerformanceRecordDO>()
                .eq(AppMarketPerformanceRecordDO::getEventId, eventId)
                .eq(AppMarketPerformanceRecordDO::getAppId, appId)
                .eq(AppMarketPerformanceRecordDO::getPerfType, perfType)
                .eq(AppMarketPerformanceRecordDO::getBenefitAccountId, benefitAccountId)
                .eq(AppMarketPerformanceRecordDO::getSource, source));
        return count != null && count > 0;
    }

    /**
     * 新增业绩记录
     *
     * @param performance 业绩记录
     * @return 新记录主键
     */
    @Override
    public Long save(AppMarketPerformanceDTO performance) {
        AppMarketPerformanceRecordDO recordDO = TransferUtils.transfer(performance, AppMarketPerformanceRecordDO.class);
        appMarketPerformanceRecordDAO.insert(recordDO);
        return recordDO.getId();
    }

    /**
     * 账户业绩明细分页
     *
     * @param query 查询条件
     * @return 明细分页, 按支付时间倒序
     */
    @Override
    public Page<AppMarketPerformanceDTO> pageAccount(AppMarketPerformanceAccountQuery query) {
        LambdaQueryWrapper<AppMarketPerformanceRecordDO> wrapper = new LambdaQueryWrapper<AppMarketPerformanceRecordDO>()
                .eq(AppMarketPerformanceRecordDO::getBenefitAccountId, query.getAccountId())
                .eq(query.getAppType() != null, AppMarketPerformanceRecordDO::getAppType, query.getAppType())
                .ge(StrUtil.isNotBlank(query.getStartMonth()), AppMarketPerformanceRecordDO::getBillMonth,
                        query.getStartMonth())
                .le(StrUtil.isNotBlank(query.getEndMonth()), AppMarketPerformanceRecordDO::getBillMonth,
                        query.getEndMonth())
                .orderByDesc(AppMarketPerformanceRecordDO::getPayTime)
                .orderByDesc(AppMarketPerformanceRecordDO::getId);
        Page<AppMarketPerformanceRecordDO> page = appMarketPerformanceRecordDAO.selectPage(
                RepositorySupport.page(query), wrapper);
        return TransferUtils.transferPage(page, AppMarketPerformanceDTO.class);
    }

    /**
     * 全员业绩汇总分页
     *
     * @param query 查询条件
     * @return 按归属人分组的个人 / 直推 / 团队业绩分页
     */
    @Override
    public Page<AppMarketPerformanceSummaryDTO> summaryPage(AppMarketPerformanceSummaryQuery query) {
        Page<Map<String, Object>> rawPage = new Page<>(query.getPageNo(), query.getPageSize());
        Page<Map<String, Object>> rows = appMarketPerformanceRecordDAO.selectMapsPage(rawPage,
                summaryWrapper(query.getAppType(), query.getBillMonth()));
        Page<AppMarketPerformanceSummaryDTO> result = new Page<>(rows.getCurrent(), rows.getSize(), rows.getTotal());
        List<AppMarketPerformanceSummaryDTO> records = rows.getRecords().stream().map(this::toSummary).toList();
        result.setRecords(records);
        return result;
    }

    /**
     * 按应用类型与结算周期汇总全部归属人业绩
     *
     * @param appType 应用类型
     * @param billMonth 结算周期
     * @return 归属人业绩汇总, 无数据返回空列表
     */
    @Override
    public List<AppMarketPerformanceSummaryDTO> summarize(AppMarketEnum.AppType appType, String billMonth) {
        List<Map<String, Object>> rows = appMarketPerformanceRecordDAO.selectMaps(
                summaryWrapper(appType, billMonth));
        return rows.stream().map(this::toSummary).toList();
    }

    /**
     * 构建归属人业绩汇总查询
     *
     * @param appType 应用类型
     * @param billMonth 结算周期
     * @return 分组查询包装器
     */
    private QueryWrapper<AppMarketPerformanceRecordDO> summaryWrapper(AppMarketEnum.AppType appType,
                                                                      String billMonth) {
        QueryWrapper<AppMarketPerformanceRecordDO> wrapper = new QueryWrapper<>();
        wrapper.select("benefit_account_id",
                        "SUM(CASE WHEN perf_type = " + AppMarketEnum.PerformanceType.PERSONAL.getCode()
                                + " THEN amount ELSE 0 END) AS personal_amount",
                        "SUM(CASE WHEN perf_type = " + AppMarketEnum.PerformanceType.DIRECT.getCode()
                                + " THEN amount ELSE 0 END) AS direct_amount")
                .eq("app_type", appType.getCode())
                .eq("bill_month", billMonth)
                .groupBy("benefit_account_id")
                .orderByAsc("benefit_account_id");
        return wrapper;
    }

    /**
     * 分组结果转汇总对象
     *
     * @param row 分组查询行
     * @return 归属人业绩汇总
     */
    private AppMarketPerformanceSummaryDTO toSummary(Map<String, Object> row) {
        Money personalAmount = Money.of(cents(row.get("personal_amount")));
        Money directAmount = Money.of(cents(row.get("direct_amount")));
        AppMarketPerformanceSummaryDTO summary = new AppMarketPerformanceSummaryDTO();
        summary.setAccountId(Long.valueOf(row.get("benefit_account_id").toString()));
        summary.setPersonalAmount(personalAmount);
        summary.setDirectAmount(directAmount);
        summary.setTeamAmount(personalAmount.add(directAmount));
        return summary;
    }

    /**
     * 汇总值转分
     *
     * @param value 数据库汇总值
     * @return 分金额
     */
    private long cents(Object value) {
        return value == null ? 0L : new BigDecimal(value.toString()).longValue();
    }
}
