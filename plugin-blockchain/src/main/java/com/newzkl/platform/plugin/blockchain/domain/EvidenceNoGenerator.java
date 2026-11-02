package com.newzkl.platform.plugin.blockchain.domain;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;

import java.time.LocalDateTime;
import java.util.Locale;

/**
 * 存证编号生成器 {@code {clientId大写}-{yyyyMMdd}-{雪花ID36进制}}
 *
 * <p>domain 落库链路与 facade 直提链路共用同一规则, 单点维护防止格式分叉;
 * 日期段人可读, 序号段为雪花 ID 的 36 进制串(双射变换, 唯一性无损, 可反解回数字),
 * 较十进制 19 位缩至约 12 位</p>
 */
public final class EvidenceNoGenerator {

    private EvidenceNoGenerator() {
    }

    /**
     * 生成存证编号
     *
     * @param clientId 存证介质客户端标识 (前缀取其大写, 如 ckc → CKC)
     * @return 存证编号
     */
    public static String generate(String clientId) {
        return StrUtil.format("{}-{}-{}", clientId.toUpperCase(Locale.ROOT),
                DateUtil.format(LocalDateTime.now(), "yyyyMMdd"),
                Long.toString(SnowflakeGenerator.getSnowflakeId(), Character.MAX_RADIX));
    }
}
