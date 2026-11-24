package com.newzkl.platform.plugin.notification.domain.service.impl;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.plugin.notification.domain.adapt.repository.DynamicConfigRepository;
import com.newzkl.platform.plugin.notification.domain.adapt.repository.DynamicRepository;
import com.newzkl.platform.plugin.notification.domain.service.DynamicMasker;
import com.newzkl.platform.plugin.notification.domain.service.DynamicQueryDomain;
import com.newzkl.platform.plugin.notification.infrastructure.entity.DynamicDO;
import com.newzkl.platform.plugin.notification.model.enums.DynamicEnum;
import com.newzkl.platform.plugin.notification.model.res.DynamicRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * 动态查询域实现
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
        int limit = Math.clamp(size, 1, MAX_SIZE);
        // 一次性取回已关闭类型编码, 全量编码取反得启用集合, 未配置的类型默认开启
        Set<String> disabledCodes = dynamicConfigRepository.listDisabledTypeCodes();
        List<Integer> enabledCodes = Arrays.stream(DynamicEnum.Type.values())
                .map(DynamicEnum.Type::getCode)
                .filter(code -> !disabledCodes.contains(String.valueOf(code)))
                .toList();
        if (enabledCodes.isEmpty()) {
            return List.of();
        }
        // 启用类型编码下推库层过滤, 直接取足条数
        List<DynamicDO> rows = dynamicRepository.listLatest(limit, enabledCodes);
        List<DynamicRes> result = new ArrayList<>(rows.size());
        for (DynamicDO row : rows) {
            DynamicEnum.Type type = row.getEventType();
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
        String displayNo = DynamicMasker.mask(row.getDisplayNo(), type);
        String subject = row.getSubject();
        if (type == DynamicEnum.Type.GOODS_CHAIN_DETAIL && StrUtil.isEmpty(subject)) {
            // 存量行主体名缺失降级展示码
            subject = displayNo;
        }
        return type.getTemplate()
                .replace("{displayNo}", StrUtil.nullToEmpty(displayNo))
                .replace("{metric}", row.getMetricValue() == null ? "" : String.valueOf(row.getMetricValue()))
                .replace("{duration}", row.getDurationSeconds() == null ? "" : String.valueOf(row.getDurationSeconds()))
                .replace("{subject}", StrUtil.nullToEmpty(subject));
    }
}
