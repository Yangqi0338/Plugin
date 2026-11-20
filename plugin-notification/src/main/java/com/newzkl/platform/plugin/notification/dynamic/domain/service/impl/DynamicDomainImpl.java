package com.newzkl.platform.plugin.notification.dynamic.domain.service.impl;

import com.newzkl.platform.plugin.notification.dynamic.domain.adapt.repository.DynamicConfigRepository;
import com.newzkl.platform.plugin.notification.dynamic.domain.adapt.repository.DynamicRepository;
import com.newzkl.platform.plugin.notification.dynamic.domain.service.DynamicDomain;
import com.newzkl.platform.plugin.notification.dynamic.infrastructure.entity.DynamicDO;
import com.newzkl.platform.plugin.notification.dynamic.model.enums.DynamicEnum;
import com.newzkl.platform.plugin.notification.dynamic.model.event.DynamicOnChainEvent;
import com.newzkl.platform.plugin.notification.dynamic.model.event.DynamicVerifyEvent;
import com.newzkl.platform.plugin.notification.dynamic.domain.service.DynamicMasker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 智能可信动态写入域实现
 *
 * <p>写入走独立事务(REQUIRES_NEW)且异常自兜, 不影响装饰器与调用方主链路;
 * 唯一键 (event_type, biz_no, biz_time) 冲突按重复事件幂等跳过</p>
 *
 * @author noah
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DynamicDomainImpl implements DynamicDomain {

    private final DynamicRepository dynamicRepository;
    private final DynamicConfigRepository dynamicConfigRepository;

    /**
     * 上链事件转写动态
     *
     * <p>按事件业务类型映射 1..N 条动态, 区块高度统计类型透传事件高度</p>
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void collectOnChain(DynamicOnChainEvent event) {
        try {
            if (event == null || event.getBizType() == null) {
                return;
            }
            for (DynamicEnum.Type type : DynamicEnum.Type.fromOnChain(event.getBizType())) {
                Long metric = type == DynamicEnum.Type.BLOCK_HEIGHT_DAILY ? event.getBlockHeight() : null;
                collectOne(type, event.getAccountType(), event.getBizNo(), event.getOccurredAt(), metric,
                        event.getBizNo(), event.getSubject());
            }
        } catch (Exception e) {
            // 装饰器已兜, 此处防其他调用点漏兜
            log.warn("上链动态写入失败, bizType : {}, bizNo : {}", event.getBizType(), event.getBizNo(), e);
        }
    }

    /**
     * 核验事件转写动态
     *
     * <p>仅核验通过产生动态, 凭证核验展示码用凭证编号, 批量核验隐藏行以凭证编号占用唯一键防同凭证重复</p>
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void collectVerify(DynamicVerifyEvent event) {
        try {
            if (event == null || event.getBizType() == null || event.getResult() == null) {
                return;
            }
            for (DynamicEnum.Type type : DynamicEnum.Type.fromVerify(event.getResult(), event.getBizType())) {
                // 批量核验统计隐藏行用凭证编号占用唯一键, 同凭证重复核验因 bizTime 不同各成一行
                String bizNoCol = type == DynamicEnum.Type.VERIFY_BATCH_DAILY ? event.getEvidenceNo() : event.getBizNo();
                // 凭证核验展示码脱敏凭证编号, 其余脱敏业务单据编号
                String displaySource = type == DynamicEnum.Type.EVIDENCE_VERIFY ? event.getEvidenceNo() : event.getBizNo();
                collectOne(type, null, bizNoCol, event.getOccurredAt(), null, displaySource, null);
            }
        } catch (Exception e) {
            log.warn("核验动态写入失败, bizType : {}, bizNo : {}", event.getBizType(), event.getBizNo(), e);
        }
    }

    /**
     * 单日统计汇总
     *
     * <p>对全部统计类型聚合当日隐藏原始行, 指标 0 不写不更(0 不展示), 汇总只涨不降保重跑幂等</p>
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void summarize(LocalDate date) {
        String eventDate = date.toString();
        for (DynamicEnum.Type type : DynamicEnum.Type.statTypes()) {
            List<DynamicDO> rows = dynamicRepository.listRawByTypeAndDate(type.getCode(), eventDate);
            long metric = type == DynamicEnum.Type.BLOCK_HEIGHT_DAILY
                    ? rows.stream().map(DynamicDO::getMetricValue).filter(Objects::nonNull).mapToLong(Long::longValue).max().orElse(0L)
                    : rows.size();
            if (metric <= 0) {
                continue;
            }
            DynamicDO summary = dynamicRepository.findSummary(type.getCode(), eventDate);
            if (summary == null) {
                dynamicRepository.insertIgnoreDuplicate(summaryRow(type, eventDate, metric));
            } else if (metric > summary.getMetricValue()) {
                dynamicRepository.updateSummaryMetric(summary.getId(), metric);
            }
        }
    }

    /**
     * 单条动态落库
     *
     * @param type          动态类型
     * @param accountType   主体类型, 可空
     * @param bizNo         业务单据编号(唯一键成分)
     * @param occurredAt    业务事件时间
     * @param metric        统计数值, 非统计类型传 null
     * @param displaySource 脱敏源串, 与 bizNo 可不同(凭证核验脱敏凭证编号)
     * @param subject       展示主体名快照, 可空(核验事件无)
     */
    private void collectOne(DynamicEnum.Type type, Integer accountType, String bizNo,
                            LocalDateTime occurredAt, Long metric, String displaySource, String subject) {
        if (!dynamicConfigRepository.isEnabled(type.getCode())) {
            return;
        }
        dynamicRepository.insertIgnoreDuplicate(baseRow(type, accountType, bizNo, occurredAt, metric, displaySource, subject));
    }

    /**
     * 事件转动态原始行公共列
     *
     * @param type          动态类型
     * @param accountType   主体类型
     * @param bizNo         业务单据编号原文
     * @param occurredAt    业务事件时间
     * @param metric        统计数值, 可空
     * @param displaySource 脱敏源串
     * @param subject       展示主体名快照, 可空
     * @return 待插入动态行
     */
    private DynamicDO baseRow(DynamicEnum.Type type, Integer accountType, String bizNo,
                              LocalDateTime occurredAt, Long metric, String displaySource, String subject) {
        DynamicDO row = new DynamicDO();
        row.setEventType(type.getCode());
        row.setKind(DynamicEnum.Kind.RAW.getCode());
        row.setVisible(type.getStrategy() == DynamicEnum.Strategy.ITEM);
        row.setBizNo(bizNo);
        row.setDisplayNo(type.getStrategy() == DynamicEnum.Strategy.ITEM
                ? DynamicMasker.mask(displaySource, type.getHeadKeep(), type.getTailKeep()) : null);
        row.setAccountType(accountType);
        row.setMetricValue(metric);
        row.setBizTime(occurredAt);
        row.setEventDate(occurredAt == null ? null : occurredAt.toLocalDate().toString());
        row.setSubject(subject);
        return row;
    }

    /**
     * 构造汇总行
     *
     * <p>以 bizNo 固定 SUMMARY、bizTime 当日零点占用唯一键防重复汇总</p>
     *
     * @param type    动态类型
     * @param eventDate 事件日期 yyyy-MM-dd
     * @param metric  统计数值
     * @return 待插入汇总行
     */
    private DynamicDO summaryRow(DynamicEnum.Type type, String eventDate, long metric) {
        LocalDate date = LocalDate.parse(eventDate);
        DynamicDO row = new DynamicDO();
        row.setEventType(type.getCode());
        row.setKind(DynamicEnum.Kind.SUMMARY.getCode());
        row.setVisible(true);
        row.setBizNo("SUMMARY");
        row.setMetricValue(metric);
        row.setBizTime(date.atStartOfDay());
        row.setEventDate(eventDate);
        return row;
    }
}
