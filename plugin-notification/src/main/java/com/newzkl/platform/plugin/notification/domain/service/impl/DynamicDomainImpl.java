package com.newzkl.platform.plugin.notification.domain.service.impl;

import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.plugin.notification.domain.adapt.repository.DynamicConfigRepository;
import com.newzkl.platform.plugin.notification.domain.adapt.repository.DynamicRepository;
import com.newzkl.platform.plugin.notification.domain.service.DynamicDomain;
import com.newzkl.platform.plugin.notification.infrastructure.entity.DynamicDO;
import com.newzkl.platform.plugin.notification.model.enums.DynamicEnum;
import com.newzkl.platform.plugin.notification.model.event.AiTaskFinishEvent;
import com.newzkl.platform.plugin.notification.model.event.DynamicOnChainEvent;
import com.newzkl.platform.plugin.notification.model.event.DynamicVerifyEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * 智能可信动态写入域实现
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
                collectOne(DynamicRawEventBuilder.builder()
                        .type(type).accountType(event.getAccountType()).bizNo(event.getBizNo())
                        .occurredAt(event.getOccurredAt()).metric(metric)
                        .displaySource(event.getBizNo()).subject(event.getSubject())
                        .build());
            }
        } catch (Exception e) {
            // 装饰器已兜, 此处防其他调用点漏兜
            log.warn("上链动态写入失败, bizType : {}, bizNo : {}", event.getBizType(), event.getBizNo(), e);
        }
    }

    /**
     * 核验事件转写动态
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void collectVerify(DynamicVerifyEvent event) {
        try {
            if (event == null || event.getBizType() == null || event.getResult() == null) {
                return;
            }
            for (DynamicEnum.Type type : DynamicEnum.Type.fromVerify(event.getResult(), event.getBizType())) {
                String bizNoCol = type == DynamicEnum.Type.VERIFY_BATCH_DAILY ? event.getEvidenceNo() : event.getBizNo();
                String displaySource = type == DynamicEnum.Type.EVIDENCE_VERIFY ? event.getEvidenceNo() : event.getBizNo();
                collectOne(DynamicRawEventBuilder.builder()
                        .type(type).bizNo(bizNoCol).occurredAt(event.getOccurredAt())
                        .displaySource(displaySource)
                        .build());
            }
        } catch (Exception e) {
            log.warn("核验动态写入失败, bizType : {}, bizNo : {}", event.getBizType(), event.getBizNo(), e);
        }
    }

    /**
     * AI 任务完成事件转写动态
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void collectAi(AiTaskFinishEvent event) {
        try {
            if (event == null || event.getScene() == null) {
                return;
            }
            for (DynamicEnum.Type type : DynamicEnum.Type.fromAi(event.getScene(), event.getSpuId())) {
                collectOne(DynamicRawEventBuilder.builder()
                        .type(type).accountType(PurseEnum.User.SUPPLIER.getCode()).bizNo(event.getTaskNo())
                        .occurredAt(event.getFinishTime()).metric(aiMetric(type, event))
                        .displaySource(aiDisplaySource(type, event))
                        .durationSeconds(type == DynamicEnum.Type.AI_VIDEO_BATCH ? event.getDurationSeconds() : null)
                        .build());
            }
        } catch (Exception e) {
            log.warn("AI 动态写入失败, scene : {}, taskNo : {}", event.getScene(), event.getTaskNo(), e);
        }
    }

    /**
     * AI 逐条行的统计数值
     *
     * @param type  动态类型
     * @param event 完成事件
     * @return 数量类类型取事件数量, 309 按场景取任务次数或视频条数, 其余传 null
     */
    private static Long aiMetric(DynamicEnum.Type type, AiTaskFinishEvent event) {
        Integer quantity = event.getQuantity();
        return switch (type) {
            case AI_IMAGE_SUPPLIER, AI_IMAGE_SCENE, AI_VIDEO_SUPPLIER, AI_VIDEO_BATCH, AI_TITLE_SPU,
                    AI_TITLE_DAILY -> quantity == null ? null : quantity.longValue();
            case AI_TASK_SUMMARY_DAILY -> summaryMetric(event);
            default -> null;
        };
    }

    /**
     * AI 任务汇总的单日计数
     *
     * <p>生图与标题一次算 1, 视频按批次成功条数</p>
     *
     * @param event 完成事件
     * @return 单日计数
     */
    private static Long summaryMetric(AiTaskFinishEvent event) {
        if (AiTaskFinishEvent.SCENE_VIDEO.equals(event.getScene())) {
            return event.getQuantity() == null ? null : event.getQuantity().longValue();
        }
        return 1L;
    }

    /**
     * AI 逐条行的展示码源串
     *
     * @param type  动态类型
     * @param event 完成事件
     * @return 供应商类型存账号 ID, SPU 类型存商品 ID, 其余无展示码
     */
    private static String aiDisplaySource(DynamicEnum.Type type, AiTaskFinishEvent event) {
        return switch (type) {
            case AI_IMAGE_SUPPLIER, AI_VIDEO_SUPPLIER -> String.valueOf(event.getAccountId());
            case AI_IMAGE_MAIN_OPT, AI_VIDEO_SPU, AI_TITLE_SPU ->
                    event.getSpuId() == null ? null : String.valueOf(event.getSpuId());
            default -> null;
        };
    }

    /**
     * 单日统计汇总
     *
     * <p>对全部统计类型聚合当日隐藏原始行, 指标 0 不写不更(0 不展示), 汇总行走插入或唯一键更新,
     * 重复执行以最新重算值落库</p>
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void summarize(LocalDate date) {
        String eventDate = date.toString();
        for (DynamicEnum.Type type : DynamicEnum.Type.statTypes()) {
            List<DynamicDO> rows = dynamicRepository.listRawByTypeAndDate(type, eventDate);
            long metric = switch (type) {
                case BLOCK_HEIGHT_DAILY -> rows.stream().map(DynamicDO::getMetricValue)
                        .filter(Objects::nonNull).mapToLong(Long::longValue).max().orElse(0L);
                case AI_TITLE_DAILY, AI_TASK_SUMMARY_DAILY -> rows.stream().map(DynamicDO::getMetricValue)
                        .filter(Objects::nonNull).mapToLong(Long::longValue).sum();
                default -> rows.size();
            };
            if (metric <= 0) {
                continue;
            }
            dynamicRepository.upsertSummary(summaryRow(type, eventDate, metric));
        }
    }

    /**
     * 单条动态落库
     *
     * @param event 单条事件转写参数
     */
    private void collectOne(DynamicRawEvent event) {
        if (!dynamicConfigRepository.isEnabled(event.type().getCode())) {
            return;
        }
        dynamicRepository.insertIgnoreDuplicate(baseRow(event));
    }

    /**
     * 事件转动态原始行公共列
     *
     * @param event 单条事件转写参数
     * @return 待插入动态行
     */
    private DynamicDO baseRow(DynamicRawEvent event) {
        DynamicEnum.Type type = event.type();
        DynamicDO row = new DynamicDO();
        row.setEventType(type);
        row.setKind(DynamicEnum.Kind.RAW);
        row.setVisible(type.getStrategy() == DynamicEnum.Strategy.ITEM);
        row.setBizNo(event.bizNo());
        row.setDisplayNo(type.getStrategy() == DynamicEnum.Strategy.ITEM ? event.displaySource() : null);
        row.setAccountType(event.accountType());
        row.setMetricValue(event.metric());
        row.setDurationSeconds(event.durationSeconds());
        row.setBizTime(event.occurredAt());
        row.setEventDate(event.occurredAt() == null ? null : event.occurredAt().toLocalDate().toString());
        row.setSubject(event.subject());
        return row;
    }

    /**
     * 构造汇总行
     *
     * <p>以 bizNo 固定 SUMMARY、bizTime 当日零点占用唯一键防重复汇总</p>
     *
     * @param type      动态类型
     * @param eventDate 事件日期 yyyy-MM-dd
     * @param metric    统计数值
     * @return 待插入汇总行
     */
    private DynamicDO summaryRow(DynamicEnum.Type type, String eventDate, long metric) {
        LocalDate date = LocalDate.parse(eventDate);
        DynamicDO row = new DynamicDO();
        row.setEventType(type);
        row.setKind(DynamicEnum.Kind.SUMMARY);
        row.setVisible(true);
        row.setBizNo("SUMMARY");
        row.setMetricValue(metric);
        row.setBizTime(date.atStartOfDay());
        row.setEventDate(eventDate);
        return row;
    }
}
