package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.utils.RedisListUtil;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.bi.action.config.BiProperties;
import com.newzkl.platform.plugin.bi.domain.adapt.api.SupplierGoodsApi;
import com.newzkl.platform.plugin.bi.domain.service.BiClientEventDomain;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.UvDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.VideoMaterialDO;
import com.newzkl.platform.plugin.bi.model.dto.VideoWatchEvent;
import com.newzkl.platform.plugin.bi.model.enums.BiClientEventGroup;
import com.newzkl.platform.plugin.bi.model.enums.BiClientEventType;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.model.req.BiEventReportReq;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 客户端 BI 事件领域实现
 *
 * <p>按 {@link BiClientEventType#getCacheStrategy()} 分流:
 * <ul>
 *   <li>{@link BiClientEventType.CacheStrategy#DWS} — 直写宽表(现有 GOODS_VISIT)</li>
 *   <li>{@link BiClientEventType.CacheStrategy#REDIS} — 推入 Redis 缓冲队列,
 *       由 {@code BiEventFlushTask} 统一刷入业务 DB(视频观看事件)</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BiClientEventDomainImpl implements BiClientEventDomain {

    private final SupplierGoodsApi supplierGoodsApi;

    private final BiEventWriteDomain eventWriteDomain;

    @Override
    public void report(BiEventReportReq req) {
        BiClientEventType eventType = req.getEventType();
        if (eventType == null) {
            return;
        }
        switch (eventType.getCacheStrategy()) {
            case DWS -> handleDws(req);
            case REDIS -> handleRedis(req);
        }
    }

    /**
     * DWS 策略: 直写宽表
     */
    private void handleDws(BiEventReportReq req) {
        if (req.getEventType() == BiClientEventType.GOODS_VISIT) {
            onGoodsVisit(req);
            return;
        }
        if (req.getEventType().getEventGroup() == BiClientEventGroup.SPU_VIDEO) {
            onSpuVideo(req);
            return;
        }
        log.warn("[BI][client-event] 未支持的 DWS 事件类型: {}", req.getEventType());
    }

    /**
     * 商品详情访问: 按 SPU 归属供应商写访客 UV
     */
    private void onGoodsVisit(BiEventReportReq req) {
        ThrowsException.isNull(req.getSpuId(), BaseErrorCode.PARAM, "商品主键不能为空");
        AccountEnum.Client client = SecurityUtils.getClient();
        ThrowsException.isFalse(client == AccountEnum.Client.USER, BaseErrorCode.PARAM, "上报身份异常");
        Long visitorId = SecurityUtils.getAccountId();
        ThrowsException.isNull(visitorId, BaseErrorCode.PARAM, "上报缺少登录会员");
        Long supplierId = supplierGoodsApi.supplierId(req.getSpuId());
        if (supplierId == null) {
            log.warn("[BI][client-event] 商品无供应商归属, 跳过访客 UV: spuId={}", req.getSpuId());
            return;
        }
        LocalDateTime occurredAt = req.getEventTime() != null ? req.getEventTime() : LocalDateTime.now();
        String statDate = occurredAt.toLocalDate().toString();
        UvDO uv = new UvDO();
        uv.setObjectId(String.valueOf(visitorId));
        uv.setStatDate(statDate);
        eventWriteDomain.write(uv, AccountEnum.Client.SUPPLIER, supplierId, req.getSpuId(),
                BiEventType.SUPPLIER_UV_VISIT, occurredAt,
                "visit:" + supplierId + ":" + statDate + ":" + visitorId);
    }

    private void onSpuVideo(BiEventReportReq req) {
        ThrowsException.isNull(req.getMaterialId(), BaseErrorCode.PARAM, "素材主键不能为空");
        ThrowsException.isNull(req.getSpuId(), BaseErrorCode.PARAM, "商品主键不能为空");
        ThrowsException.isTrue(StrUtil.isBlank(req.getSessionId()), BaseErrorCode.PARAM, "会话ID不能为空");
        Long visitorId = SecurityUtils.getAccountId();
        ThrowsException.isNull(visitorId, BaseErrorCode.PARAM, "上报缺少登录会员");
        Long supplierId = supplierGoodsApi.supplierId(req.getSpuId());
        if (supplierId == null) {
            log.warn("[BI][client-event] 商品短视频无供应商归属, 跳过: spuId={}, materialId={}",
                    req.getSpuId(), req.getMaterialId());
            return;
        }
        LocalDateTime occurredAt = req.getEventTime() != null ? req.getEventTime() : LocalDateTime.now();
        VideoMaterialDO row = new VideoMaterialDO();
        row.setMaterialId(req.getMaterialId());
        row.setVisitorId(String.valueOf(visitorId));
        BiClientEventType eventType = req.getEventType();
        switch (eventType) {
            case SPU_VIDEO_GOODS_EXPOSURE -> row.setExposureCount(1L);
            case SPU_VIDEO_PLAY -> fillPlayProgress(row, req);
            case SPU_VIDEO_GOODS_CLICK -> row.setProductClickCount(1L);
            case SPU_VIDEO_LIKE -> row.setLikeCount(1L);
            case SPU_VIDEO_UNLIKE -> row.setLikeCount(-1L);
            case SPU_VIDEO_COMMENT -> row.setCommentCount(1L);
            default -> {
                log.warn("[BI][client-event] 未支持的商品短视频事件: {}", eventType);
                return;
            }
        }
        String eventSubject = eventType == BiClientEventType.SPU_VIDEO_LIKE
                || eventType == BiClientEventType.SPU_VIDEO_UNLIKE
                ? String.valueOf(visitorId) : req.getSessionId();
        String eventId = eventType.name() + ":" + req.getMaterialId() + ":" + eventSubject;
        eventWriteDomain.write(row, AccountEnum.Client.SUPPLIER, supplierId, req.getMaterialId(),
                BiEventType.valueOf(eventType.name()), occurredAt, eventId);
    }

    private void fillPlayProgress(VideoMaterialDO row, BiEventReportReq req) {
        row.setPlayPv(1L);
        if (req.getDurationMs() == null || req.getDurationMs() <= 0
                || req.getPlayPosition() == null || req.getPlayPosition() < 0) {
            return;
        }
        double progress = req.getPlayPosition() * 1000.0 / req.getDurationMs();
        if (progress >= BiProperties.videoMaterialEffectivePlayRatio) {
            row.setEffectivePlayCount(1L);
        }
        if (progress >= BiProperties.videoMaterialCompletionRatio) {
            row.setFinishedPlayCount(1L);
        }
    }

    /**
     * Redis 策略: 推入缓冲队列, 等定时任务刷库
     */
    private void handleRedis(BiEventReportReq req) {
        ThrowsException.isNull(req.getFactId(), BaseErrorCode.PARAM, "事实主键不能为空");
        ThrowsException.isTrue(StrUtil.isBlank(req.getSessionId()), BaseErrorCode.PARAM, "会话ID不能为空");
        Long userId = SecurityUtils.getAccountId();
        ThrowsException.isNull(userId, BaseErrorCode.PARAM, "上报缺少登录用户");
        VideoWatchEvent event = new VideoWatchEvent();
        event.setUserId(userId);
        event.setCourseChapterId(req.getFactId());
        event.setSessionId(req.getSessionId());
        event.setEventType(req.getEventType());
        event.setEventTime(req.getEventTime() != null ? req.getEventTime() : LocalDateTime.now());
        event.setWatchDurationCentisecond(toCentisecond(req.getWatchDuration()));
        event.setPlayPositionCentisecond(toCentisecond(req.getPlayPosition()));
        try {
            String bufferKey = RedisEnum.Key.BI_EVENT_BUFFER.getCode(req.getEventType().name());
            RedisListUtil.pushLast(bufferKey, JSONUtil.toJsonStr(event));
        } catch (Exception e) {
            log.error("[BI][video-watch] 事件写入 Redis 缓冲失败: userId={}, chapterId={}, sessionId={}",
                    userId, req.getFactId(), req.getSessionId(), e);
        }
    }

    /**
     * 秒转百分秒; null 或负数视为 0
     */
    private int toCentisecond(Integer seconds) {
        return seconds == null || seconds < 0 ? 0 : seconds * 100;
    }
}
