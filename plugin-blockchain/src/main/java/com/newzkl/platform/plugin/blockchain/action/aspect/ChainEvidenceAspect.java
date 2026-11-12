package com.newzkl.platform.plugin.blockchain.action.aspect;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.model.annotation.ChainBizNoField;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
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
     * 注入字段: 链上交易 hash
     */
    private static final String FIELD_TX_HASH = "chainTxHash";

    /**
     * 注入字段: 存证编号
     */
    private static final String FIELD_NO = "evidenceNo";

    /**
     * 出参类标注元数据缓存 (含 Optional.empty 负缓存, 避免未标注类反复反射扫描)
     */
    private static final Map<Class<?>, Optional<EvidenceMeta>> META_CACHE = new ConcurrentHashMap<>();

    /**
     * 知链存证领域端口
     */
    private final EvidenceDomain evidenceDomain;

    /**
     * Spring 共享 ObjectMapper (沿用应用的序列化配置)
     */
    private final ObjectMapper objectMapper;

    /**
     * 环绕拦截: 放行主业务后按出参标注注入存证展示字段
     *
     * @param pjp 连接点
     * @return 主业务返回值, 有注入点时替换为注入后的 JSON 树 (响应壳结构不变)
     * @throws Throwable 主业务异常原样抛出, 不在本切面吞噬范围
     */
    @Around("@annotation(com.newzkl.platform.base.common.ddd.action.evidence.ChainEvidenceView)")
    public Object enhance(ProceedingJoinPoint pjp) throws Throwable {
        return fill(pjp.proceed());
    }

    /**
     * 注入存证展示字段 (剥响应壳→按类元数据收集→按 (bizType, accountType) 分组批查→转 JSON 树
     * 注入到标注字段同级→写回响应体; 任一环节异常只打日志并返回原响应体)
     *
     * <p>命中映射按对象同一性 (IdentityHashMap) 存取: 出参模型普遍继承 BaseRes 的 id 级
     * equals/hashCode, 内容相等的两个不同对象不允许互相覆盖命中记录</p>
     *
     * @param body 主业务返回体, 支持 PlatformResult 壳 / IPage / Collection / 单对象
     * @return 注入后的响应体 (无注入点时为原对象, 有注入点时壳不变 data 换 JSON 树)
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

    /**
     * 从返回体收集注入目标并按元数据分组 (仅收类上有标注且业务编号非空的元素;
     * distinct 只作用于查询编号集, 同号多对象全部注入)
     */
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
     * 展开返回体元素 (IPage 记录 / 集合 / 单对象), 与 {@link #flattenNodes} 的展开顺序严格对齐
     */
    private List<Object> flatten(Object data) {
        return switch (data) {
            case IPage<?> page -> new ArrayList<>(page.getRecords());
            case Collection<?> items -> new ArrayList<>(items);
            default -> List.of(data);
        };
    }

    /**
     * 展开 JSON 树节点 (与 {@link #flatten} 对同一返回体的展开顺序一致: IPage 取 records 数组,
     * 集合取数组元素, 单对象取根节点)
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
     * 把存证展示字段注入到目标 JSON 对象 (null 字段跳过, 保持 NON_NULL 序列化语义)
     */
    private void inject(ObjectNode node, BlockEvidenceDTO record) {
        if (record.getChainTxHash() != null) {
            node.put(FIELD_TX_HASH, record.getChainTxHash());
        }
        if (record.getEvidenceNo() != null) {
            node.put(FIELD_NO, record.getEvidenceNo());
        }
    }

    /**
     * 写回响应体 (PlatformResult 壳原对象替换 data, 裸返回体直接替换为 JSON 树)
     */
    @SuppressWarnings("unchecked")
    private Object replace(Object body, JsonNode root) {
        if (body instanceof PlatformResult<?> result) {
            ((PlatformResult<Object>) result).setData(root);
            return body;
        }
        return root;
    }

    /**
     * 解析出参类的存证标注元数据 (沿父类链先找标注字段再找无参标注 getter, 每类只认一个标注成员;
     * 无标注返回 empty 走负缓存)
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
     * 标注元数据 (field 与 getter 恰有一个非 null, 决定业务编号读取方式)
     *
     * @param bizType     存证业务类型
     * @param accountType 存证归属链账户口径
     * @param field       业务编号来源字段 (getter 方式为 null)
     * @param getter      业务编号来源无参方法 (字段方式为 null)
     */
    private record EvidenceMeta(BizType bizType, PurseEnum.User accountType, Field field, Method getter) {
        /**
         * 读取目标对象的存证业务编号
         *
         * @param target 出参对象
         * @return 业务编号字符串, 来源值为 null 时返回 null
         */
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
     * @param ref   出参对象 (以对象为键回查命中记录)
     * @param bizNo 已读取的存证业务编号
     */
    private record Target(Object ref, String bizNo) {
    }
}
