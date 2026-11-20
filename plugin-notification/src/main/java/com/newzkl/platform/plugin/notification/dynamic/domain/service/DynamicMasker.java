package com.newzkl.platform.plugin.notification.dynamic.domain.service;

/**
 * 动态展示码脱敏
 *
 * @author noah
 */
public class DynamicMasker {

    private DynamicMasker() {
    }

    /**
     * 动态展示码脱敏
     *
     * <p>保留前 headKeep 位与后 tailKeep 位, 中间以 '*' 填充; 长度不足保留尾部其余打码</p>
     *
     * @param raw      原始编号
     * @param headKeep 保留头部位数
     * @param tailKeep 保留尾部位数
     * @return 脱敏后的展示码, null 或空串返回原文
     */
    public static String mask(String raw, int headKeep, int tailKeep) {
        if (raw == null || raw.isEmpty()) {
            return raw;
        }
        int length = raw.length();
        if (length <= headKeep + tailKeep) {
            int keep = Math.max(length - headKeep, 0);
            return "*".repeat(length - keep) + raw.substring(length - keep);
        }
        return raw.substring(0, headKeep) + "*".repeat(length - headKeep - tailKeep) + raw.substring(length - tailKeep);
    }
}
