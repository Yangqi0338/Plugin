package com.newzkl.platform.plugin.notification.dynamic.domain.service.impl;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.plugin.notification.dynamic.domain.adapt.repository.DynamicConfigRepository;
import com.newzkl.platform.plugin.notification.dynamic.domain.adapt.repository.DynamicRepository;
import com.newzkl.platform.plugin.notification.dynamic.domain.service.DynamicQueryDomain;
import com.newzkl.platform.plugin.notification.dynamic.infrastructure.entity.DynamicDO;
import com.newzkl.platform.plugin.notification.dynamic.model.enums.DynamicEnum;
import com.newzkl.platform.plugin.notification.dynamic.model.res.DynamicRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 智能可信动态查询域实现
 *
 * <p>查询侧渲染模板文案: 写入时算好的脱敏展示码与事件快照主体名直接替换占位符;
 * 关闭类型过滤并预留冗余量, 防过滤后不足条数</p>
 *
 * @author noah
 */
@Service
@RequiredArgsConstructor
public class DynamicQueryDomainImpl implements DynamicQueryDomain {

    /**
     * latest 条数上限, 防超大 size 拖库
     */
    private static final int MAX_SIZE = 50;

    private final DynamicRepository dynamicRepository;
    private final DynamicConfigRepository dynamicConfigRepository;

    @Override
    public List<DynamicRes> latest(int size) {
        int limit = Math.min(Math.max(size, 1), MAX_SIZE);
        // 追加冗余量, 开关过滤与未知类型跳过后仍足条数
        List<DynamicDO> rows = dynamicRepository.listLatest(limit * 2);
        List<DynamicRes> result = new ArrayList<>(limit);
        for (DynamicDO row : rows) {
            if (result.size() >= limit) {
                break;
            }
            DynamicEnum.Type type = DynamicEnum.Type.of(row.getEventType());
            if (type == null || !dynamicConfigRepository.isEnabled(type.getCode())) {
                continue;
            }
            DynamicRes res = new DynamicRes();
            res.setEventType(type.getCode());
            res.setContent(render(type, row));
            result.add(res);
        }
        return result;
    }

    /**
     * 渲染类型文案模板
     *
     * <p>纯函数, 素材全部取自行内快照; 存量行主体名缺失时降级脱敏展示码</p>
     *
     * @param type 动态类型
     * @param row  动态行
     * @return 已替换占位符的文案
     */
    static String render(DynamicEnum.Type type, DynamicDO row) {
        String subject = row.getSubject();
        if (type == DynamicEnum.Type.GOODS_CHAIN_DETAIL && StrUtil.isEmpty(subject)) {
            // 存量行主体名缺失降级脱敏展示码
            subject = row.getDisplayNo();
        }
        return type.getTemplate()
                .replace("{displayNo}", StrUtil.nullToEmpty(row.getDisplayNo()))
                .replace("{metric}", row.getMetricValue() == null ? "" : String.valueOf(row.getMetricValue()))
                .replace("{subject}", StrUtil.nullToEmpty(subject));
    }
}
