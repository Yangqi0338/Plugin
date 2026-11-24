package com.newzkl.platform.plugin.notification.domain.service;

import com.newzkl.platform.plugin.notification.model.enums.DynamicEnum;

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
     * @return 脱敏后的展示码, null 或空串返回原文
     */
    public static String mask(String raw, DynamicEnum.Type type) {
        if (raw == null || raw.isEmpty()) {
            return raw;
        }
        if (type == DynamicEnum.Type.AI_IMAGE_MAIN_OPT || type == DynamicEnum.Type.AI_VIDEO_SPU
                || type == DynamicEnum.Type.AI_TITLE_SPU) {
            return maskSpu(raw);
        }
        int length = raw.length();
        if (length <= type.getHeadKeep() + type.getTailKeep()) {
            int keep = Math.max(length - type.getHeadKeep(), 0);
            return "*".repeat(length - keep) + raw.substring(length - keep);
        }
        return raw.substring(0, type.getHeadKeep()) + "*".repeat(length - type.getHeadKeep() - type.getTailKeep())
                + raw.substring(length - type.getTailKeep());
    }

    /**
     * SPU 展示码固定格式
     *
     * <p>统一展示 {@code SPU****} 加商品 ID 后 4 位, 不受原始 ID 长度影响</p>
     *
     * @param raw 商品 ID 字符串
     * @return 固定格式展示码
     */
    private static String maskSpu(String raw) {
        if (raw.length() <= 4) {
            return "SPU****" + raw;
        }
        return "SPU****" + raw.substring(raw.length() - 4);
    }
}
