package com.newzkl.platform.plugin.bi.domain.support;

import cn.hutool.crypto.SecureUtil;
import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetEvidenceCardRes;

import java.time.LocalDate;

/**
 * 可信存证记录卡片装配器 (处理批次/摘要指纹读侧确定性生成, 无库表落值)
 *
 * <p>以 数据集类型+门店 为种子 SHA-256 确定性生成, 同店同数据集重复调用结果恒定;
 * 摘要指纹种子不含日期(门店级固定), 处理批次种子含当日日期(每日更新)</p>
 *
 * @author noah
 */
public final class DatasetEvidenceCardAssembler {

    /**
     * 生成字符表 (数字+大写字母 36 进制)
     */
    private static final String ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    /**
     * 摘要指纹生成长度
     */
    private static final int FINGERPRINT_LENGTH = 20;

    /**
     * 摘要指纹脱敏保留前位数
     */
    private static final int FINGERPRINT_HEAD = 6;

    /**
     * 摘要指纹脱敏保留后位数
     */
    private static final int FINGERPRINT_TAIL = 4;

    private DatasetEvidenceCardAssembler() {
    }

    /**
     * 装配可信存证记录卡片
     *
     * @param datasetType 数据集类型 (种子组成部分)
     * @param storeId     门店 id (种子组成部分)
     * @param storeName   门店名称 (权属主体)
     * @param day         处理批次归属日期
     * @return 卡片出参
     */
    public static DatasetEvidenceCardRes assemble(DatasetTypeEnum datasetType, Long storeId,
                                                  String storeName, LocalDate day) {
        DatasetEvidenceCardRes res = new DatasetEvidenceCardRes();
        res.setBatchNo(batchNo(datasetType, storeId, day));
        res.setFingerprint(fingerprint(datasetType, storeId));
        res.setSubject(storeName);
        return res;
    }

    /**
     * 生成处理批次 (首位大写字母+2位字母数字-年月日-4位字母数字, 例 S1D-20261220-2DT0)
     *
     * @param datasetType 数据集类型 (种子组成部分)
     * @param storeId     门店 id (种子组成部分)
     * @param day         归属日期 (进尾段种子, 跨日即变)
     * @return 处理批次编号
     */
    private static String batchNo(DatasetTypeEnum datasetType, Long storeId, LocalDate day) {
        String seed = seed(datasetType, storeId);
        String head = randomAlnum(seed + "|batch-head", 3, true);
        String tail = randomAlnum(seed + "|batch-" + day, 4, false);
        return head + "-" + day.toString().replace("-", "") + "-" + tail;
    }

    /**
     * 生成摘要指纹展示串 (0x 前缀 + 前6位 + 省略 + 后4位)
     *
     * @param datasetType 数据集类型 (种子组成部分)
     * @param storeId     门店 id (种子组成部分)
     * @return 脱敏指纹展示串
     */
    private static String fingerprint(DatasetTypeEnum datasetType, Long storeId) {
        String raw = randomAlnum(seed(datasetType, storeId) + "|fingerprint", FINGERPRINT_LENGTH, false);
        return "0x" + raw.substring(0, FINGERPRINT_HEAD) + "..."
                + raw.substring(raw.length() - FINGERPRINT_TAIL);
    }

    /**
     * 种子串 (数据集类型编码+门店 id, 门店级与数据集级双维区分)
     *
     * @param datasetType 数据集类型
     * @param storeId     门店 id
     * @return 种子串
     */
    private static String seed(DatasetTypeEnum datasetType, Long storeId) {
        return datasetType.name() + ":" + storeId;
    }

    /**
     * 种子哈希确定性取字符 (SHA-256 十六进制串每 2 位取字节映射字符表, 同种子结果恒定)
     *
     * @param seed        种子串
     * @param length      取字符数 (上限 32, SHA-256 单轮可供应量)
     * @param letterFirst 首位是否限定大写字母
     * @return 确定性数字字母串
     */
    private static String randomAlnum(String seed, int length, boolean letterFirst) {
        String hex = SecureUtil.sha256(seed);
        StringBuilder builder = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            int value = Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
            char ch;
            if (i == 0 && letterFirst) {
                ch = ALPHABET.charAt(value % 26 + 10);
            } else {
                ch = ALPHABET.charAt(value % ALPHABET.length());
            }
            builder.append(ch);
        }
        return builder.toString();
    }
}
