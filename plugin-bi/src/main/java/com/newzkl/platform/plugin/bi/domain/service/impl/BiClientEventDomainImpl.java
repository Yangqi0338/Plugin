package com.newzkl.platform.plugin.bi.domain.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.content.domain.video.VideoDomain;
import com.newzkl.platform.base.biz.content.model.entity.VideoStatContextDTO;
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
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BiClientEventDomainImpl implements BiClientEventDomain {

    private final SupplierGoodsApi supplierGoodsApi;

    private final BiEventWriteDomain eventWriteDomain;

    private final VideoDomain videoDomain;

    @Override
    public void report(BiEventReportReq req) {
        BiClientEventType eventType = req.getEventType();
        if (eventType == null || req.getEventGroup() == null) {
            return;
        }
        if (req.getEventGroup() == BiClientEventGroup.SPU_VIDEO) {
            handleSpuVideo(req);
            return;
        }
        switch (eventType.getCacheStrategy()) {
            case DWS -> handleDws(req);
            case REDIS -> handleRedis(req);
        }
    }

    private void handleDws(BiEventReportReq req) {
        if (req.getEventType() == BiClientEventType.GOODS_VISIT) {
            onGoodsVisit(req);
            return;
        }
        log.warn("[BI][client-event] 未支持的 DWS 事件类型: {}", req.getEventType());
    }

    private void onGoodsVisit(BiEventReportReq req) {
        ThrowsException.isNull(req.getSpuId(), BaseErrorCode.PARAM, "商品主键不能为空");
        AccountEnum.Client client = SecurityUtils.getClient();
        ThrowsException.isFalse(client == AccountEnum.Client.USER, BaseErrorCode.PARAM, "上报身份异常");
        Long visitorId = SecurityUtils.getAccountId();
        ThrowsException.isNull(visitorId, BaseErrorCode.PARAM, "上报缺少登录会员");
        Long supplierId = supplierGoodsApi.supplierId(req.getSpuId());
        LocalDateTime occurredAt = occurredAt(req);
        writeGoodsUv(req.getSpuId(), supplierId, visitorId, occurredAt);
    }

    private void handleSpuVideo(BiEventReportReq req) {
        ThrowsException.isNull(req.getVideoId(), BaseErrorCode.PARAM, "视频主键不能为空");
        ThrowsException.isTrue(StrUtil.isBlank(req.getSessionId()), BaseErrorCode.PARAM, "会话ID不能为空");
        Long visitorId = SecurityUtils.getAccountId();
        ThrowsException.isNull(visitorId, BaseErrorCode.PARAM, "上报缺少登录会员");
        VideoStatContextDTO context = videoDomain.statContext(req.getVideoId());
        if (context == null || context.getSupplierId() == null || context.getMaterialId() == null) {
            log.warn("[BI][client-event] 商品短视频无法解析统计归属, 跳过: videoId={}", req.getVideoId());
            return;
        }
        LocalDateTime occurredAt = occurredAt(req);
        switch (req.getEventType()) {
            case SPU_VIDEO_GOODS_EXPOSURE -> {
                VideoMaterialDO row = newRow(context, visitorId);
                row.setExposureCount(1L);
                writeRow(row, context, BiEventType.SPU_VIDEO_GOODS_EXPOSURE, occurredAt,
                        req.getEventType().name() + ":" + req.getVideoId() + ":" + req.getSessionId());
            }
            case GOODS_VISIT -> onSpuVideoGoodsVisit(req, context, visitorId, occurredAt);
            case VIDEO_PLAY -> {
                VideoMaterialDO row = newRow(context, visitorId);
                row.setPlayPv(1L);
                writeRow(row, context, BiEventType.VIDEO_PLAY, occurredAt,
                        "VIDEO_PLAY:" + req.getVideoId() + ":" + req.getSessionId());
            }
            case VIDEO_PAUSE, VIDEO_EXIT -> writePlayProgress(req, context, visitorId, occurredAt);
            default -> log.warn("[BI][client-event] 未支持的商品短视频事件: {}", req.getEventType());
        }
    }

    private void onSpuVideoGoodsVisit(BiEventReportReq req, VideoStatContextDTO context,
                                      Long visitorId, LocalDateTime occurredAt) {
        ThrowsException.isNull(context.getSpuId(), BaseErrorCode.PARAM, "视频商品主键不能为空");
        Long supplierId = supplierGoodsApi.supplierId(context.getSpuId());
        if (supplierId == null || !supplierId.equals(context.getSupplierId())) {
            log.warn("[BI][client-event] 视频商品归属不一致, 跳过点击: videoId={}, spuId={}",
                    req.getVideoId(), context.getSpuId());
            return;
        }
        writeGoodsUv(context.getSpuId(), supplierId, visitorId, occurredAt);
        VideoMaterialDO row = newRow(context, visitorId);
        row.setProductClickCount(1L);
        writeRow(row, context, BiEventType.GOODS_VISIT, occurredAt,
                "GOODS_VISIT:" + req.getVideoId() + ":" + req.getSessionId());
    }

    private void writeGoodsUv(Long spuId, Long supplierId, Long visitorId, LocalDateTime occurredAt) {
        if (supplierId == null) {
            log.warn("[BI][client-event] 商品无供应商归属, 跳过访客 UV: spuId={}", spuId);
            return;
        }
        String statDate = occurredAt.toLocalDate().toString();
        UvDO uv = new UvDO();
        uv.setObjectId(String.valueOf(visitorId));
        uv.setStatDate(statDate);
        eventWriteDomain.write(uv, AccountEnum.Client.SUPPLIER, supplierId, spuId,
                BiEventType.SUPPLIER_UV_VISIT, occurredAt,
                "visit:" + supplierId + ":" + statDate + ":" + visitorId);
    }

    private void writePlayProgress(BiEventReportReq req, VideoStatContextDTO context,
                                   Long visitorId, LocalDateTime occurredAt) {
        Integer durationMs = context.getDurationMs();
        if (durationMs == null || durationMs <= 0) {
            return;
        }
        if (req.getWatchDuration() != null && req.getWatchDuration() >= 0
                && req.getWatchDuration() * 1000.0 / durationMs >= BiProperties.videoMaterialEffectivePlayRatio) {
            VideoMaterialDO effective = newRow(context, visitorId);
            effective.setEffectivePlayCount(1L);
            writeRow(effective, context, BiEventType.valueOf(req.getEventType().name()), occurredAt,
                    "VIDEO_EFFECTIVE:" + req.getVideoId() + ":" + req.getSessionId());
        }
        if (req.getEventType() == BiClientEventType.VIDEO_EXIT && Boolean.TRUE.equals(req.getEnded())
                && req.getPlayPosition() != null && req.getPlayPosition() >= 0
                && req.getPlayPosition() * 1000.0 / durationMs >= BiProperties.videoMaterialCompletionRatio) {
            VideoMaterialDO finished = newRow(context, visitorId);
            finished.setFinishedPlayCount(1L);
            writeRow(finished, context, BiEventType.VIDEO_EXIT, occurredAt,
                    "VIDEO_FINISH:" + req.getVideoId() + ":" + req.getSessionId());
        }
    }

    private VideoMaterialDO newRow(VideoStatContextDTO context, Long visitorId) {
        VideoMaterialDO row = new VideoMaterialDO();
        row.setVideoId(context.getVideoId());
        row.setMaterialId(context.getMaterialId());
        row.setVisitorId(String.valueOf(visitorId));
        return row;
    }

    private void writeRow(VideoMaterialDO row, VideoStatContextDTO context, BiEventType eventType,
                          LocalDateTime occurredAt, String eventId) {
        eventWriteDomain.write(row, AccountEnum.Client.SUPPLIER, context.getSupplierId(), context.getVideoId(),
                eventType, occurredAt, eventId);
    }

    private LocalDateTime occurredAt(BiEventReportReq req) {
        return req.getEventTime() != null ? req.getEventTime() : LocalDateTime.now();
    }

    /**
     * Redis 策略: 推入课程观看缓冲队列, 等定时任务刷库
     */
    private void handleRedis(BiEventReportReq req) {
        ThrowsException.isNull(req.getVideoId(), BaseErrorCode.PARAM, "课程视频标识不能为空");
        ThrowsException.isTrue(StrUtil.isBlank(req.getSessionId()), BaseErrorCode.PARAM, "会话ID不能为空");
        Long userId = SecurityUtils.getAccountId();
        ThrowsException.isNull(userId, BaseErrorCode.PARAM, "上报缺少登录用户");
        VideoWatchEvent event = new VideoWatchEvent();
        event.setUserId(userId);
        event.setCourseChapterId(req.getVideoId());
        event.setSessionId(req.getSessionId());
        event.setEventType(req.getEventType());
        event.setEventTime(occurredAt(req));
        event.setWatchDurationCentisecond(toCentisecond(req.getWatchDuration()));
        event.setPlayPositionCentisecond(toCentisecond(req.getPlayPosition()));
        try {
            String bufferKey = RedisEnum.Key.BI_EVENT_BUFFER.getCode(req.getEventType().name());
            RedisListUtil.pushLast(bufferKey, JSONUtil.toJsonStr(event));
        } catch (Exception e) {
            log.error("[BI][video-watch] 事件写入 Redis 缓冲失败: userId={}, chapterId={}, sessionId={}",
                    userId, req.getVideoId(), req.getSessionId(), e);
        }
    }

    /**
     * 秒转百分秒; null 或负数视为 0
     */
    private int toCentisecond(Integer seconds) {
        return seconds == null || seconds < 0 ? 0 : seconds * 100;
    }
}
