package com.newzkl.platform.plugin.blockchain.action.aspect;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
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
     * 无标注类内嵌集合字段缓存 (含负缓存, 空列表即无内嵌集合或自身已标注)
     */
    private static final Map<Class<?>, List<Field>> NESTED_CACHE = new ConcurrentHashMap<>();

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
     *
     * <p>IPage/集合出参平铺; 单对象自身入列, 自身无标注时其内嵌集合元素一层展开追加</p>
     */
    private List<Object> flatten(Object data) {
        return switch (data) {
            case IPage<?> page -> new ArrayList<>(page.getRecords());
            case Collection<?> items -> new ArrayList<>(items);
            default -> flattenNested(data);
        };
    }

    /**
     * 单对象展开: 自身入列后按 {@link #nestedCollectionFields} 枚举内嵌集合, 逐字段追加非空元素
     *
     * <p>只展开一层 (元素不再递归); 与 {@link #flattenNodes} 依赖同一字段枚举保序配对</p>
     *
     * @param data 单对象出参
     * @return 条目列表 (自身 + 内嵌集合元素)
     */
    private List<Object> flattenNested(Object data) {
        List<Object> items = new ArrayList<>();
        items.add(data);
        for (Field field : nestedCollectionFields(data.getClass())) {
            Object value;
            try {
                value = field.get(data);
            } catch (IllegalAccessException e) {
                throw new IllegalStateException("存证出参内嵌集合读取失败, class : " + data.getClass().getName(), e);
            }
            if (value instanceof Collection<?> elements) {
                elements.stream().filter(Objects::nonNull).forEach(items::add);
            }
        }
        return items;
    }

    /**
     * 展开 JSON 树节点, 与 {@link #flatten} 展开顺序严格对齐
     *
     * <p>单对象分支同样追加内嵌集合字段的序列化数组元素, 字段名与枚举顺序一致保配对</p>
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
            default -> {
                nodes.add(root);
                for (Field field : nestedCollectionFields(data.getClass())) {
                    JsonNode array = root.get(field.getName());
                    if (array != null && array.isArray()) {
                        array.forEach(node -> {
                            if (node != null && !node.isNull()) {
                                nodes.add(node);
                            }
                        });
                    }
                }
            }
        }
        return nodes;
    }

    /**
     * 枚举类内嵌集合字段 (沿父类链, 仅实例 Collection 类型字段, 反射可读写)
     *
     * <p>自身类已标注 {@link ChainBizNoField} 时返回空列表 (顶层条目优先, 防重复展开);
     * 序列化侧不可见的字段 (@JsonIgnore / @JsonProperty WRITE_ONLY) 跳过, 保证与 JSON 树配对</p>
     *
     * @param clazz 出参类
     * @return 有序字段列表, 无则空列表
     */
    private static List<Field> nestedCollectionFields(Class<?> clazz) {
        return NESTED_CACHE.computeIfAbsent(clazz, key -> {
            if (resolveMeta(key).isPresent()) {
                return List.of();
            }
            List<Field> fields = new ArrayList<>();
            for (Class<?> current = key; current != null && current != Object.class; current = current.getSuperclass()) {
                for (Field field : current.getDeclaredFields()) {
                    if (!Collection.class.isAssignableFrom(field.getType()) || Modifier.isStatic(field.getModifiers())) {
                        continue;
                    }
                    JsonIgnore ignore = field.getAnnotation(JsonIgnore.class);
                    JsonProperty property = field.getAnnotation(JsonProperty.class);
                    boolean hidden = ignore != null
                            || (property != null && property.access() == JsonProperty.Access.WRITE_ONLY);
                    if (hidden) {
                        continue;
                    }
                    field.setAccessible(true);
                    fields.add(field);
                }
            }
            return List.copyOf(fields);
        });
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
