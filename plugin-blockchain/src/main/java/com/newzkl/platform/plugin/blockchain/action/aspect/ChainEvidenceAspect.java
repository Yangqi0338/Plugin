package com.newzkl.platform.plugin.blockchain.action.aspect;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.model.annotation.ChainBizNoField;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.vo.ChainVO;
import com.newzkl.platform.base.common.ddd.model.vo.ChainVOBuilder;
import com.newzkl.platform.plugin.blockchain.domain.EvidenceDomain;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 存证出参增强切面
 * @author noah
 */
@Slf4j
@Aspect
@Order(Ordered.LOWEST_PRECEDENCE)
@Component
@RequiredArgsConstructor
public class ChainEvidenceAspect {
    /**
     * 出参类标注元数据缓存 (含负缓存)
     */
    private static final Map<Class<?>, Optional<EvidenceMeta>> META_CACHE = new ConcurrentHashMap<>();

    /**
     * 知链存证领域端口
     */
    private final EvidenceDomain evidenceDomain;

    /**
     * Spring 共享 ObjectMapper
     */
    private final ObjectMapper objectMapper;

    /**
     * 环绕拦截, 放行主业务后注入存证展示信息
     *
     * @return 主业务返回值, 有注入点时 data 替换为注入后的 JSON 树
     */
    @Around("@annotation(com.newzkl.platform.base.common.ddd.action.evidence.ChainEvidenceView)")
    public Object enhance(ProceedingJoinPoint pjp) throws Throwable {
        return fill(pjp.proceed());
    }

    /**
     * 注入存证展示信息 (分组批查后以 chain 对象注入到标注字段同级, 异常只打日志返回原响应体)
     *
     * @return 注入后的响应体
     */
    Object fill(Object body) {
        try {
            Object data = body instanceof PlatformResult<?> result ? result.getData() : body;
            if (data == null) {
                return body;
            }
            List<Object> items = flatten(data);
            Map<EvidenceMeta, List<Target>> groups = collect(items);
            if (groups.isEmpty()) {
                return body;
            }
            Map<Object, BlockEvidenceDTO> hits = new IdentityHashMap<>();
            for (Map.Entry<EvidenceMeta, List<Target>> entry : groups.entrySet()) {
                EvidenceMeta meta = entry.getKey();
                List<Target> targets = entry.getValue();
                List<String> bizNos = targets.stream().map(Target::bizNo).distinct().toList();
                Map<String, BlockEvidenceDTO> views = evidenceDomain.viewByBizNos(meta.bizType(), bizNos, meta.accountType().getCode());
                for (Target target : targets) {
                    BlockEvidenceDTO record = views.get(target.bizNo());
                    if (record != null) {
                        hits.put(target.ref(), record);
                    }
                }
            }
            if (hits.isEmpty()) {
                return body;
            }
            JsonNode root = objectMapper.valueToTree(data);
            List<JsonNode> nodes = flattenNodes(root, data);
            for (int i = 0; i < items.size(); i++) {
                BlockEvidenceDTO record = hits.get(items.get(i));
                if (record != null && nodes.get(i) instanceof ObjectNode node) {
                    inject(node, record);
                }
            }
            return replace(body, root);
        } catch (Exception e) {
            log.error("存证出参注入失败", e);
            return body;
        }
    }

    private Map<EvidenceMeta, List<Target>> collect(List<Object> items) {
        Map<EvidenceMeta, List<Target>> groups = new LinkedHashMap<>();
        for (Object item : items) {
            Optional<EvidenceMeta> meta = META_CACHE.computeIfAbsent(item.getClass(), ChainEvidenceAspect::resolveMeta);
            if (meta.isEmpty()) {
                continue;
            }
            String bizNo = meta.get().readBizNo(item);
            if (bizNo == null) {
                continue;
            }
            groups.computeIfAbsent(meta.get(), key -> new ArrayList<>()).add(new Target(item, bizNo));
        }
        return groups;
    }

    /**
     * 展开返回体元素, 与 {@link #flattenNodes} 展开顺序严格对齐
     */
    private List<Object> flatten(Object data) {
        return switch (data) {
            case IPage<?> page -> new ArrayList<>(page.getRecords());
            case Collection<?> items -> new ArrayList<>(items);
            default -> List.of(data);
        };
    }

    /**
     * 展开 JSON 树节点, 与 {@link #flatten} 展开顺序严格对齐
     */
    private List<JsonNode> flattenNodes(JsonNode root, Object data) {
        List<JsonNode> nodes = new ArrayList<>();
        switch (data) {
            case IPage<?> page -> {
                JsonNode records = root.get("records");
                if (records != null) {
                    records.forEach(nodes::add);
                }
            }
            case Collection<?> items -> root.forEach(nodes::add);
            default -> nodes.add(root);
        }
        return nodes;
    }

    /**
     * 以 chain 对象 (ChainVO) 注入到标注字段同级, hash 与存证编号全 null 时不生成
     */
    private void inject(ObjectNode node, BlockEvidenceDTO record) {
        if (record.getChainTxHash() == null && record.getEvidenceNo() == null) {
            return;
        }
        ChainVO chain = ChainVOBuilder.builder().clientId(record.getClientId())
                .chainTxHash(record.getChainTxHash())
                .evidenceNo(record.getEvidenceNo())
                .evidenceState(record.getEvidenceState())
                .evidenceTime(record.getEvidenceTime())
                .blockHeight(record.getBlockHeight())
                .chainName(record.getChainName())
                .bizTypeDesc(record.getBizTypeDesc())
                .build();
        node.set("chain", objectMapper.valueToTree(chain));
    }

    @SuppressWarnings("unchecked")
    private Object replace(Object body, JsonNode root) {
        if (body instanceof PlatformResult<?> result) {
            ((PlatformResult<Object>) result).setData(root);
            return body;
        }
        return root;
    }

    /**
     * 解析出参类的标注元数据, 沿父类链先字段后 getter, 无标注返回 empty
     */
    private static Optional<EvidenceMeta> resolveMeta(Class<?> clazz) {
        for (Class<?> current = clazz; current != null && current != Object.class; current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                ChainBizNoField annotation = field.getAnnotation(ChainBizNoField.class);
                if (annotation != null) {
                    field.setAccessible(true);
                    return Optional.of(new EvidenceMeta(annotation.bizType(), annotation.accountType(), field, null));
                }
            }
        }
        for (Class<?> current = clazz; current != null && current != Object.class; current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                ChainBizNoField annotation = method.getAnnotation(ChainBizNoField.class);
                if (annotation != null && method.getParameterCount() == 0
                        && method.getReturnType() != void.class && !Modifier.isStatic(method.getModifiers())) {
                    method.setAccessible(true);
                    return Optional.of(new EvidenceMeta(annotation.bizType(), annotation.accountType(), null, method));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * 标注元数据
     *
     * @param bizType     存证业务类型
     * @param accountType 存证归属链账户口径
     * @param field       业务编号来源字段 (getter 方式为 null)
     * @param getter      业务编号来源无参方法 (字段方式为 null)
     */
    private record EvidenceMeta(BizType bizType, PurseEnum.User accountType, Field field, Method getter) {
        String readBizNo(Object target) {
            try {
                Object value = field != null ? field.get(target) : getter.invoke(target);
                return value == null ? null : String.valueOf(value);
            } catch (IllegalAccessException | InvocationTargetException e) {
                throw new IllegalStateException("存证业务编号读取失败, class : " + target.getClass().getName(), e);
            }
        }
    }
    /**
     * 注入目标
     *
     * @param ref   出参对象
     * @param bizNo 已读取的存证业务编号
     */
    private record Target(Object ref, String bizNo) {
    }
}
