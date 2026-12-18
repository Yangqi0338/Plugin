package com.newzkl.platform.plugin.bi.domain.support;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PersonalEnum;
import com.newzkl.platform.plugin.bi.model.dto.channel.DatasetEvidenceDTO;
import com.newzkl.platform.plugin.bi.model.enums.DatasetTypeEnum;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetFieldRes;
import com.newzkl.platform.plugin.bi.model.res.channel.DatasetRecordRes;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 数据记录行脱敏字段装配器 (subject 明文只在本类解析, 出参一律脱敏值)
 *
 * <p>字段目录按原型 6 类数据集明细行维护, 键缺失出 null 由前端 "-" 兜底;
 * 存证编码/信息载要/上链节点为行级公共要素, fields 只放数据集差异化字段</p>
 *
 * @author noah
 */
@Slf4j
public final class DatasetFieldAssembler {

    /**
     * 注册来源静态文案 (当前版本仅小程序商城, 原型口径)
     */
    private static final String REGISTER_SOURCE = "小程序商城";

    private DatasetFieldAssembler() {
    }

    /**
     * 装配数据记录行 (行级公共要素 + 按数据集字段目录脱敏字段)
     *
     * @param datasetType 本次查询归集数据集
     * @param evidence    存证明细 (subject 明文)
     * @param storeNames  门店名映射 (storeId → 名称, 读侧已知门店)
     * @return 记录行出参
     */
    public static DatasetRecordRes assemble(DatasetTypeEnum datasetType, DatasetEvidenceDTO evidence,
                                            Map<Long, String> storeNames) {
        DatasetRecordRes res = new DatasetRecordRes();
        res.setId(evidence.getId());
        res.setDatasetType(datasetType);
        res.setBizType(evidence.getBizType());
        res.setNodeName(StrUtil.blankToDefault(evidence.getBizTypeDesc(),
                evidence.getBizType() == null ? null : evidence.getBizType().name()));
        res.setEvidenceNo(maskKeep(evidence.getEvidenceNo(), 6, 4));
        res.setSummary(evidence.getSummary());
        res.setEventTime(evidence.getBizTime() != null ? evidence.getBizTime() : evidence.getEvidenceTime());
        JSONObject subject = parseSubject(evidence);
        res.setFields(fields(datasetType, evidence, subject, storeNames));
        return res;
    }

    /**
     * 解析快照 JSON (解析失败返回空对象, 字段集按缺失兜底)
     *
     * @param evidence 存证明细
     * @return 快照 JSON 对象
     */
    private static JSONObject parseSubject(DatasetEvidenceDTO evidence) {
        if (StrUtil.isBlank(evidence.getSubject())) {
            return new JSONObject();
        }
        try {
            return JSONUtil.parseObj(evidence.getSubject());
        } catch (Exception e) {
            log.warn("数据记录快照解析失败, 字段集按缺失展示, evidenceId : {}", evidence.getId());
            return new JSONObject();
        }
    }

    /**
     * 按数据集取字段目录装配
     *
     * @param datasetType 数据集类型
     * @param evidence    存证明细
     * @param subject     快照 JSON
     * @param storeNames  门店名映射
     * @return 脱敏字段列表
     */
    private static List<DatasetFieldRes> fields(DatasetTypeEnum datasetType, DatasetEvidenceDTO evidence,
                                                JSONObject subject, Map<Long, String> storeNames) {
        if (datasetType == null) {
            return List.of();
        }
        return switch (datasetType) {
            case MEMBER -> memberFields(subject, evidence, storeNames);
            case GOODS -> goodsFields(subject);
            case ORDER -> orderFields(subject);
            case FULFILLMENT -> fulfillmentFields(subject, evidence);
            case CONSUMPTION -> consumptionFields(subject, evidence, storeNames);
            case BEHAVIOR -> behaviorFields(subject, evidence);
        };
    }

    /**
     * 会员数据集字段目录
     */
    private static List<DatasetFieldRes> memberFields(JSONObject subject, DatasetEvidenceDTO evidence,
                                                      Map<Long, String> storeNames) {
        List<DatasetFieldRes> fields = new ArrayList<>();
        fields.add(new DatasetFieldRes("memberNo", "会员标识", maskKeep(firstOf(subject, "memberNo", "memberId"), 1, 2)));
        fields.add(new DatasetFieldRes("head", "头像", subject.getStr("head")));
        fields.add(new DatasetFieldRes("registerSource", "注册来源", REGISTER_SOURCE));
        fields.add(new DatasetFieldRes("storeName", "来源门店", maskStore(storeNames.get(evidence.getStoreId()))));
        fields.add(new DatasetFieldRes("gender", "会员性别", genderLabel(subject.getStr("gender"))));
        fields.add(new DatasetFieldRes("memberStatus", "会员状态", null));
        fields.add(new DatasetFieldRes("updateTime", "最近更新时间", recordTime(evidence)));
        fields.add(new DatasetFieldRes("memberLevel", "会员等级", null));
        return fields;
    }

    /**
     * 商品数据集字段目录
     */
    private static List<DatasetFieldRes> goodsFields(JSONObject subject) {
        List<DatasetFieldRes> fields = new ArrayList<>();
        fields.add(new DatasetFieldRes("spuId", "商品ID", maskKeep(subject.getStr("spuId"), 4, 2)));
        fields.add(new DatasetFieldRes("img", "主图", subject.getStr("img")));
        fields.add(new DatasetFieldRes("title", "标题", subject.getStr("title")));
        fields.add(new DatasetFieldRes("skuSpecs", "规格", joinList(subject, "skuSpecs")));
        fields.add(new DatasetFieldRes("state", "商品状态", stateLabel(subject.getStr("state"))));
        fields.add(new DatasetFieldRes("categoryName", "类目", subject.getStr("categoryName")));
        fields.add(new DatasetFieldRes("brandName", "品牌", null));
        fields.add(new DatasetFieldRes("score", "商品评分", null));
        fields.add(new DatasetFieldRes("salePrice", "售价", subject.getStr("salePrice")));
        fields.add(new DatasetFieldRes("tags", "标签", joinList(subject, "tags")));
        return fields;
    }

    /**
     * 订单数据集字段目录
     */
    private static List<DatasetFieldRes> orderFields(JSONObject subject) {
        List<DatasetFieldRes> fields = new ArrayList<>();
        fields.add(new DatasetFieldRes("orderNo", "订单号", maskKeep(subject.getStr("orderNo"), 6, 4)));
        fields.add(new DatasetFieldRes("orderTime", "下单时间", subject.getStr("orderTime")));
        fields.add(new DatasetFieldRes("goodsCount", "商品数量", subject.getStr("goodsCount")));
        fields.add(new DatasetFieldRes("payAmount", "实付金额", subject.getStr("payAmount")));
        fields.add(new DatasetFieldRes("orderSource", "订单来源", REGISTER_SOURCE));
        return fields;
    }

    /**
     * 履约数据集字段目录
     */
    private static List<DatasetFieldRes> fulfillmentFields(JSONObject subject, DatasetEvidenceDTO evidence) {
        List<DatasetFieldRes> fields = new ArrayList<>();
        String deliverNo = firstOf(subject, "deliverNo", "expressNo");
        fields.add(new DatasetFieldRes("deliverNo", "单号",
                maskKeep(StrUtil.blankToDefault(deliverNo, subject.getStr("orderNo")), 6, 4)));
        fields.add(new DatasetFieldRes("time", "时间", recordTime(evidence)));
        fields.add(new DatasetFieldRes("relatedOrderNo", "关联对象标识", maskKeep(subject.getStr("orderNo"), 6, 4)));
        fields.add(new DatasetFieldRes("supplierId", "发货方标识", maskKeep(subject.getStr("supplierId"), 2, 2)));
        fields.add(new DatasetFieldRes("fulfillmentState", "履约状态", fulfillmentState(evidence.getBizType())));
        fields.add(new DatasetFieldRes("expressCompanyName", "承运商", subject.getStr("expressCompanyName")));
        fields.add(new DatasetFieldRes("expressNo", "物流单号", maskKeep(subject.getStr("expressNo"), 4, 2)));
        fields.add(new DatasetFieldRes("fulfillDays", "履约时间", fulfillDays(subject, evidence)));
        return fields;
    }

    /**
     * 消费数据集字段目录 (画像键, 组装时点定格)
     */
    private static List<DatasetFieldRes> consumptionFields(JSONObject subject, DatasetEvidenceDTO evidence,
                                                           Map<Long, String> storeNames) {
        JSONObject portrait = subject.getJSONObject("portrait") == null ? new JSONObject()
                : subject.getJSONObject("portrait");
        List<DatasetFieldRes> fields = new ArrayList<>();
        fields.add(new DatasetFieldRes("head", "头像", portrait.getStr("head")));
        fields.add(new DatasetFieldRes("nickname", "昵称", maskName(portrait.getStr("nickname"))));
        fields.add(new DatasetFieldRes("gender", "性别", genderLabel(portrait.getStr("gender"))));
        fields.add(new DatasetFieldRes("memberId", "会员标识", maskKeep(portrait.getStr("memberId"), 1, 3)));
        fields.add(new DatasetFieldRes("memberRole", "会员角色", null));
        fields.add(new DatasetFieldRes("storeName", "来源门店", maskStore(storeNames.get(evidence.getStoreId()))));
        fields.add(new DatasetFieldRes("consumeOrderCount", "消费订单数",
                appendUnit(portrait.getStr("consumeOrderCount"), "笔")));
        fields.add(new DatasetFieldRes("rebuy", "复购状态", rebuyLabel(portrait.getStr("rebuy"))));
        fields.add(new DatasetFieldRes("netAmountBucket", "净消费金额区间",
                amountBucket(portrait.getStr("netAmount"))));
        fields.add(new DatasetFieldRes("avgAmountBucket", "平均客单价区间",
                amountBucket(portrait.getStr("avgAmount"))));
        fields.add(new DatasetFieldRes("favoriteCategory", "常购类目", portrait.getStr("favoriteCategory")));
        fields.add(new DatasetFieldRes("latestConsumeTime", "最近消费时间",
                maskDay(portrait.getStr("latestConsumeTime"))));
        return fields;
    }

    /**
     * 行为数据集字段目录
     */
    private static List<DatasetFieldRes> behaviorFields(JSONObject subject, DatasetEvidenceDTO evidence) {
        List<DatasetFieldRes> fields = new ArrayList<>();
        fields.add(new DatasetFieldRes("evidenceNo", "行为记录标识", maskKeep(evidence.getEvidenceNo(), 4, 4)));
        fields.add(new DatasetFieldRes("memberId", "行为用户标识", maskKeep(subject.getStr("memberId"), 1, 3)));
        fields.add(new DatasetFieldRes("behaviorType", "行为类型", subject.getStr("behaviorType")));
        fields.add(new DatasetFieldRes("objectId", "关联对象标识", maskKeep(subject.getStr("objectId"), 4, 2)));
        fields.add(new DatasetFieldRes("objectType", "关联对象类型", subject.getStr("objectType")));
        fields.add(new DatasetFieldRes("behaviorTime", "行为时间", maskDayKeepTime(subject.getStr("behaviorTime"))));
        fields.add(new DatasetFieldRes("entry", "行为入口", null));
        fields.add(new DatasetFieldRes("watchDuration", "浏览时长区间", durationBucket(subject.getStr("watchDuration"))));
        fields.add(new DatasetFieldRes("sourceChannel", "行为来源渠道", null));
        return fields;
    }

    /**
     * 依序取第一个非空键值 (键不存在/空串跳过)
     *
     * @param subject 快照 JSON
     * @param keys    键序列
     * @return 首个非空值, 无返回 null
     */
    private static String firstOf(JSONObject subject, String... keys) {
        for (String key : keys) {
            String value = subject.getStr(key, null);
            if (StrUtil.isNotBlank(value)) {
                return value;
            }
        }
        return null;
    }

    /**
     * 列表键转顿号拼接文案
     *
     * @param subject 快照 JSON
     * @param key     列表键
     * @return 拼接文案, 空返回 null
     */
    private static String joinList(JSONObject subject, String key) {
        List<Object> list = subject.getBeanList(key, Object.class);
        if (list == null || list.isEmpty()) {
            return null;
        }
        return list.stream().map(String::valueOf).reduce((a, b) -> a + "、" + b).orElse(null);
    }

    /**
     * 保留前缀后缀中间脱敏 (中间不足 2 位返回原文)
     *
     * @param value   原文
     * @param prefix  保留前缀位数
     * @param suffix  保留后缀位数
     * @return 脱敏文案, 空返回 null
     */
    private static String maskKeep(String value, int prefix, int suffix) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        int middle = value.length() - prefix - suffix;
        if (middle < 2) {
            return value;
        }
        return value.substring(0, prefix) + "*".repeat(middle) + value.substring(value.length() - suffix);
    }

    /**
     * 姓名/昵称脱敏 (首字 + **)
     *
     * @param value 原文
     * @return 脱敏文案, 空返回 null
     */
    private static String maskName(String value) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        return value.substring(0, 1) + "**";
    }

    /**
     * 门店名脱敏 (前 1 后 1 中间 ****)
     *
     * @param value 门店名
     * @return 脱敏文案, 空返回 null
     */
    private static String maskStore(String value) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        if (value.length() < 3) {
            return value;
        }
        return value.substring(0, 1) + "****" + value.substring(value.length() - 1);
    }

    /**
     * 记录时间文案 (当日「今日 HH:mm」, 跨天「yyyy-MM-dd HH:mm」)
     *
     * @param evidence 存证明细
     * @return 时间文案, 无时间返回 null
     */
    private static String recordTime(DatasetEvidenceDTO evidence) {
        LocalDateTime time = evidence.getBizTime() != null ? evidence.getBizTime() : evidence.getEvidenceTime();
        if (time == null) {
            return null;
        }
        if (time.toLocalDate().equals(LocalDate.now())) {
            return "今日 " + time.format(DateTimeFormatter.ofPattern("HH:mm"));
        }
        return time.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }

    /**
     * 性别文案 (枚举名转展示值, 未知返回 null)
     *
     * @param gender 枚举名
     * @return 男/女, 无法识别返回 null
     */
    private static String genderLabel(String gender) {
        if (StrUtil.isBlank(gender)) {
            return null;
        }
        try {
            return PersonalEnum.Gender.valueOf(gender).getValue();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * 商品状态文案 (枚举名转展示值)
     *
     * @param state 枚举名
     * @return 展示值, 无法识别返回 null
     */
    private static String stateLabel(String state) {
        if (StrUtil.isBlank(state)) {
            return null;
        }
        try {
            return SpuEnum.State.valueOf(state).getValue();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * 履约状态文案 (上链类型映射 已发货/已签收/已结算)
     *
     * @param bizType 上链业务类型
     * @return 履约状态文案, 未收录返回 null
     */
    private static String fulfillmentState(BizType bizType) {
        if (bizType == null) {
            return null;
        }
        return switch (bizType) {
            case LOGISTICS_DELIVERY -> "已发货";
            case LOGISTICS_SIGNED -> "已签收";
            case ORDER_SETTLE -> "已结算";
            default -> null;
        };
    }

    /**
     * 复购状态文案
     *
     * @param rebuy 画像布尔值 ("true"/"false")
     * @return 已复购/未复购, 缺失返回 null
     */
    private static String rebuyLabel(String rebuy) {
        if (StrUtil.isBlank(rebuy)) {
            return null;
        }
        return Boolean.parseBoolean(rebuy) ? "已复购" : "未复购";
    }

    /**
     * 金额分桶文案 (＜¥500 / ¥500-¥1000 / ¥1000-¥5000 / ¥5000-¥10000 / 万位+"+")
     *
     * @param amount 金额原文 (元)
     * @return 档位文案, 无法解析返回 null
     */
    private static String amountBucket(String amount) {
        if (StrUtil.isBlank(amount)) {
            return null;
        }
        BigDecimal value;
        try {
            value = new BigDecimal(amount);
        } catch (NumberFormatException e) {
            return null;
        }
        if (value.compareTo(BigDecimal.valueOf(500)) < 0) {
            return "＜¥500";
        }
        if (value.compareTo(BigDecimal.valueOf(1000)) < 0) {
            return "¥500-¥1000";
        }
        if (value.compareTo(BigDecimal.valueOf(5000)) < 0) {
            return "¥1000-¥5000";
        }
        if (value.compareTo(BigDecimal.valueOf(10000)) < 0) {
            return "¥5000-¥10000";
        }
        return value.divide(BigDecimal.valueOf(10000), 1, RoundingMode.DOWN).stripTrailingZeros().toPlainString()
                + "万+";
    }

    /**
     * 浏览时长分桶文案 (10s-30s / 30s+)
     *
     * @param seconds 时长秒数原文
     * @return 档位文案, 无法解析返回 null
     */
    private static String durationBucket(String seconds) {
        if (StrUtil.isBlank(seconds)) {
            return null;
        }
        try {
            long value = Long.parseLong(seconds);
            return value <= 30 ? "10s-30s" : "30s+";
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 日期日脱敏 (yyyy-MM-**)
     *
     * @param time 日期时间原文 (yyyy-MM-ddTHH:mm:ss)
     * @return 脱敏文案, 无法解析返回 null
     */
    private static String maskDay(String time) {
        if (StrUtil.isBlank(time)) {
            return null;
        }
        try {
            return LocalDateTime.parse(time).format(DateTimeFormatter.ofPattern("yyyy-MM-**"));
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 行为时间日脱敏保留时分 (yyyy-MM-** HH:mm)
     *
     * @param time 日期时间原文
     * @return 脱敏文案, 无法解析返回 null
     */
    private static String maskDayKeepTime(String time) {
        if (StrUtil.isBlank(time)) {
            return null;
        }
        try {
            return LocalDateTime.parse(time).format(DateTimeFormatter.ofPattern("yyyy-MM-** HH:mm"));
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 履约时长文案 (下单时间到履约时间天数, 同一天计 1 天)
     *
     * @param subject  快照 JSON
     * @param evidence 存证明细
     * @return 「N天」文案, 无法计算返回 null
     */
    private static String fulfillDays(JSONObject subject, DatasetEvidenceDTO evidence) {
        String orderTime = subject.getStr("orderTime");
        LocalDateTime end = evidence.getBizTime() != null ? evidence.getBizTime() : evidence.getEvidenceTime();
        if (StrUtil.isBlank(orderTime) || end == null) {
            return null;
        }
        try {
            long days = Duration.between(LocalDateTime.parse(orderTime), end).toDays() + 1;
            return days + "天";
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 数值补单位 (空原样返回)
     *
     * @param value 数值原文
     * @param unit  单位文案
     * @return 带单位文案, 空返回 null
     */
    private static String appendUnit(String value, String unit) {
        return StrUtil.isBlank(value) ? null : value + unit;
    }
}
