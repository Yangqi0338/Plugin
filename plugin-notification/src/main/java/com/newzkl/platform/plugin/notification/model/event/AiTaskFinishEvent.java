package com.newzkl.platform.plugin.notification.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * AI 任务完成事件(动态侧镜像)
 *
 * <p>镜像 biz-ai 域的 {@code AiTaskFinishEvent}, 保留动态写入需要的字段, 按字段名反序列化;
 * 与 biz-ai 事件类物理隔离, 防枚举 JSON 序列化口径互相牵连</p>
 *
 * @author noah
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiTaskFinishEvent implements Serializable {

    /**
     * 本平台任务号(标题无任务号, 为调用级雪花号; 幂等键成分)
     */
    private String taskNo;

    /**
     * 账号 ID(发起任务的供应商账号)
     */
    private Long accountId;

    /**
     * 场景代码
     * @ext 生图/生视频为 biz-ai 场景编码 name, 标题固定 PRODUCT_TITLE
     */
    private String scene;

    /**
     * 成功数量
     * @ext 生图为实际转存张数, 视频为实际交付条数, 标题为 1(一次调用)
     */
    private Integer quantity;

    /**
     * 关联商品 ID
     * @ext 视频任务从请求快照解析, 生图/标题暂无绑定传 null
     */
    private Long spuId;

    /**
     * 业务发生时间(任务成功时刻)
     */
    private LocalDateTime finishTime;

    /**
     * 批次号
     * @ext 生图取任务所属批次号(单任务批次同值); 视频为批次号; 标题为空
     */
    private String batchNo;

    /**
     * 视频时长(秒)
     * @ext 视频批次完成事件使用, 其余场景为空
     */
    private Integer durationSeconds;

    /**
     * 场景图(营销广告套图)
     */
    public static final String SCENE_IMAGE_SCENE = "SCENE";

    /**
     * 商品主图套图
     */
    public static final String SCENE_IMAGE_MAIN = "MAIN_IMAGE_SET";

    /**
     * 白底图
     */
    public static final String SCENE_IMAGE_WHITE_BG = "WHITE_BG";

    /**
     * 商品详情页套图
     */
    public static final String SCENE_IMAGE_DETAIL = "DETAIL_PAGE_SET";

    /**
     * 图片设计
     */
    public static final String SCENE_IMAGE_DESIGN = "IMAGE_DESIGN";

    /**
     * 图生视频
     */
    public static final String SCENE_VIDEO = "VIDEO_GENERATE";

    /**
     * 标题生成
     */
    public static final String SCENE_TITLE = "PRODUCT_TITLE";
}
