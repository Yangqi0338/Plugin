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
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.plugin.bi.action.config.BiProperties;
import com.newzkl.platform.plugin.bi.domain.adapt.api.StoreContextApi;
import com.newzkl.platform.plugin.bi.domain.adapt.api.SupplierGoodsApi;
import com.newzkl.platform.plugin.bi.domain.service.BiClientEventDomain;
import com.newzkl.platform.plugin.bi.domain.service.BiEventWriteDomain;
import com.newzkl.platform.plugin.bi.infrastructure.entity.channel.StoreFlowDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.UvDO;
import com.newzkl.platform.plugin.bi.infrastructure.entity.supplier.VideoMaterialDO;
import com.newzkl.platform.plugin.bi.model.dto.VideoWatchEvent;
import com.newzkl.platform.plugin.bi.model.event.BehaviorDatasetEvent;
import com.newzkl.platform.plugin.bi.model.enums.BiClientEventGroup;
import com.newzkl.platform.plugin.bi.model.enums.BiClientEventType;
import com.newzkl.platform.plugin.bi.model.enums.BiEventType;
import com.newzkl.platform.plugin.bi.model.req.BiEventReportReq;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 客户端 BI 事件领域实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BiClientEventDomainImpl implements BiClientEventDomain {

    /**
     * 行为存证 eventId 时间戳格式 (精确到秒, 同秒同行为幂等)
     */
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final SupplierGoodsApi supplierGoodsApi;

    private final StoreContextApi storeContextApi;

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
        if (req.getEventGroup() == BiClientEventGroup.STORE_FLOW) {
            handleStoreFlow(req);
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

    /**
     * 门店流量事件: 页面曝光/页面浏览/访客进入, 直写渠道商门店流量宽表
     *
     * <p>主体隔离 = 归属渠道商 user_id + 门店 store_id 双维度; 门店归属解析失败按归属缺失跳过, 不写不报错</p>
     */
    private void handleStoreFlow(BiEventReportReq req) {
        BiEventType flowType = storeFlowTypeOf(req.getEventType());
        if (flowType == null) {
            log.warn("[BI][client-event] 未支持的门店流量事件类型: {}", req.getEventType());
            return;
        }
        if (req.getStoreId() == null) {
            log.warn("[BI][client-event] 门店流量事件缺少门店归属, 跳过: eventType={}", req.getEventType());
            return;
        }
        AccountEnum.Client client = SecurityUtils.getClient();
        ThrowsException.isFalse(client == AccountEnum.Client.USER, BaseErrorCode.PARAM, "上报身份异常");
        Long visitorId = SecurityUtils.getAccountId();
        ThrowsException.isNull(visitorId, BaseErrorCode.PARAM, "上报缺少登录会员");
        Long channelId = storeContextApi.channelId(req.getStoreId());
        if (channelId == null) {
            log.warn("[BI][client-event] 门店归属渠道商解析失败, 跳过: storeId={}", req.getStoreId());
            return;
        }
        LocalDateTime occurredAt = occurredAt(req);
        writeStoreFlow(req.getStoreId(), channelId, flowType, String.valueOf(visitorId), null, occurredAt,
                "store:" + req.getEventType().name() + ":" + req.getStoreId() + ":" + visitorId + ":"
                        + StrUtil.blankToDefault(req.getPage(), "-") + ":" + occurredAt.format(FORMATTER));
    }

    /**
     * 门店流量事件类型到流量指标映射 (映射单一权威)
     */
    private BiEventType storeFlowTypeOf(BiClientEventType eventType) {
        return switch (eventType) {
            case PAGE_EXPOSE -> BiEventType.STORE_PAGE_EXPOSE;
            case PAGE_VIEW -> BiEventType.STORE_PAGE_VIEW;
            case STORE_VISIT -> BiEventType.STORE_VISITOR;
            default -> null;
        };
    }

    private void onGoodsVisit(BiEventReportReq req) {
        ThrowsException.isNull(req.getSpuId(), BaseErrorCode.PARAM, "商品主键不能为空");
        AccountEnum.Client client = SecurityUtils.getClient();
        ThrowsException.isFalse(client == AccountEnum.Client.USER, BaseErrorCode.PARAM, "上报身份异常");
        Long visitorId = SecurityUtils.getAccountId();
        ThrowsException.isNull(visitorId, BaseErrorCode.PARAM, "上报缺少登录会员");
        Long supplierId = supplierGoodsApi.supplierId(req.getSpuId());
        LocalDateTime occurredAt = occurredAt(req);
        writeGoodsUv(req.getSpuId(), supplierId, visitorId, occurredAt, req.getStoreId());
        writeStoreGoodsVisit(req.getSpuId(), req.getStoreId(), visitorId, occurredAt);
        publishBehavior(visitorId, "GOODS_VISIT", "SPU", String.valueOf(req.getSpuId()), occurredAt,
                null, req.getSessionId(),
                "bhv-GOODS_VISIT-" + visitorId + "-" + req.getSpuId() + "-" + occurredAt.format(FORMATTER));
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
        writeGoodsUv(context.getSpuId(), supplierId, visitorId, occurredAt, null);
        VideoMaterialDO row = newRow(context, visitorId);
        row.setProductClickCount(1L);
        writeRow(row, context, BiEventType.GOODS_VISIT, occurredAt,
                "GOODS_VISIT:" + req.getVideoId() + ":" + req.getSessionId());
    }

    /**
     * 供应商商品访客 UV 写入 (携带门店时同访客同日跨门店各记一行)
     */
    private void writeGoodsUv(Long spuId, Long supplierId, Long visitorId, LocalDateTime occurredAt, Long storeId) {
        if (supplierId == null) {
            log.warn("[BI][client-event] 商品无供应商归属, 跳过访客 UV: spuId={}", spuId);
            return;
        }
        String statDate = occurredAt.toLocalDate().toString();
        UvDO uv = new UvDO();
        uv.setObjectId(String.valueOf(visitorId));
        uv.setStatDate(statDate);
        uv.setStoreId(storeId);
        eventWriteDomain.write(uv, AccountEnum.Client.SUPPLIER, supplierId, spuId,
                BiEventType.SUPPLIER_UV_VISIT, occurredAt,
                "visit:" + supplierId + ":" + statDate + ":" + visitorId
                        + (storeId == null ? "" : ":" + storeId));
    }

    /**
     * 商品访问门店维度落表 (storeId 缺失或归属解析失败只跳过门店维度, 供应商 UV 不受影响)
     */
    private void writeStoreGoodsVisit(Long spuId, Long storeId, Long visitorId, LocalDateTime occurredAt) {
        if (storeId == null) {
            return;
        }
        Long channelId = storeContextApi.channelId(storeId);
        if (channelId == null) {
            log.warn("[BI][client-event] 商品访问门店归属渠道商解析失败, 跳过门店维度: spuId={}, storeId={}",
                    spuId, storeId);
            return;
        }
        writeStoreFlow(storeId, channelId, BiEventType.STORE_GOODS_VISIT, String.valueOf(visitorId), spuId,
                occurredAt, "store:GOODS_VISIT:" + storeId + ":" + visitorId + ":" + occurredAt.format(FORMATTER));
    }

    /**
     * 门店流量宽表统一写入 (delta 恒 +1, 幂等键由调用方按事件语义确定性生成)
     */
    private void writeStoreFlow(Long storeId, Long channelId, BiEventType flowType, String objectId,
                                Long factId, LocalDateTime occurredAt, String eventId) {
        StoreFlowDO row = new StoreFlowDO();
        row.setStoreId(storeId);
        row.setFlowType(flowType);
        row.setObjectId(objectId);
        row.setCount(1);
        eventWriteDomain.write(row, AccountEnum.Client.CHANNEL, channelId, factId, flowType, occurredAt, eventId);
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
            publishBehavior(visitorId, "VIDEO_EFFECTIVE_PLAY", "VIDEO", String.valueOf(req.getVideoId()),
                    occurredAt, req.getWatchDuration(), req.getSessionId(),
                    "bhv-VIDEO_EFFECTIVE_PLAY-" + visitorId + "-" + req.getVideoId() + "-" + req.getSessionId());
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
     * 发布行为数据集存证事件 (免费存证, 归属渠道商由消费端按会员档案反查; 失败不阻断上报主流程)
     */
    private void publishBehavior(Long memberId, String behaviorType, String objectType, String objectId,
                                 LocalDateTime occurredAt, Integer watchDuration, String sessionId, String eventId) {
        try {
            MQUtil.send(MQ.Tag.BEHAVIOR_DATASET, new BehaviorDatasetEvent(eventId, memberId, behaviorType,
                    objectType, objectId, occurredAt, watchDuration, sessionId));
        } catch (Exception e) {
            log.warn("[BI][behavior-dataset] 行为存证事件投递失败: memberId={}, behaviorType={}, eventId={}",
                    memberId, behaviorType, eventId, e);
        }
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
