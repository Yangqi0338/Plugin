package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.course.facade.LearningContentFacade;
import com.newzkl.platform.base.biz.course.facade.model.LearningVisitHeatRpcReq;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.plugin.bi.domain.adapt.api.LearningContentApi;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * {@link LearningContentApi} 出站实现, 经 {@link LearningContentFacade} 跨域累加热度指数
 *
 * @author KC
 */
@Slf4j
@Component
public class LearningContentApiImpl implements LearningContentApi {

    @RpcReference
    private LearningContentFacade learningContentFacade;

    @Override
    public void incrVisitHeat(Long courseId) {
        try {
            learningContentFacade.incrVisitHeat(LearningVisitHeatRpcReq.of(courseId));
        } catch (Exception e) {
            log.warn("[BI] UV 热度累加通知失败, 丢当次 UV 分: courseId={}", courseId, e);
        }
    }
}
