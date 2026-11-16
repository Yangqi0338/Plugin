package com.newzkl.platform.plugin.bi.domain.adapt.api;

/**
 * 学习内容热度出站端口(消费侧通知)
 *
 * <p>UV 去重命中(当日首次有效访问)后由本端口通知内容域累加热度指数</p>
 */
public interface LearningContentApi {

    /**
     * 通知有效访问 UV 事实, 累加热度指数
     *
     * <p>调用方须保证同一账号同内容同统计日仅通知一次; 实现层失败只告警不抛出
     * (丢当次 UV 分属可接受损失, 不做补偿重试)</p>
     *
     * @param courseId 学习内容主键
     */
    void incrVisitHeat(Long courseId);
}
