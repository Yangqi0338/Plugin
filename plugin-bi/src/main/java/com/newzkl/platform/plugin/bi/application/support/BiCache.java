package com.newzkl.platform.plugin.bi.application.support;

import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import lombok.extern.slf4j.Slf4j;

import java.util.function.Supplier;

/**
 * BI 查询缓存工具
 *
 * <p>统一「先读缓存 → 未命中则加载并写缓存」范式; 加载结果为 null 时不写缓存</p>
 */
@Slf4j
public final class BiCache {

    private BiCache() {
    }

    /**
     * 带缓存取值
     *
     * @param key    缓存键
     * @param ttl    过期秒数
     * @param loader 未命中时的加载逻辑
     * @return 缓存或新加载值; 加载结果为 null 时不缓存并返回 null
     */
    public static <T> T getOrSet(String key, long ttl, Supplier<T> loader) {
        T cached = RedisUtil.get(key);
        if (cached != null) {
            return cached;
        }
        T value = loader.get();
        if (value == null) {
            return null;
        }
        try {
            RedisUtil.set(key, value, ttl);
        } catch (Exception e) {
            log.warn("写入 BI 缓存失败 key={}", key, e);
        }
        return value;
    }

    /**
     * 驱逐缓存
     *
     * @param keys 缓存键
     */
    public static void evict(String... keys) {
        try {
            RedisUtil.del(keys);
        } catch (Exception e) {
            log.warn("驱逐 BI 缓存失败 keys={}", String.join(",", keys), e);
        }
    }
}