package com.newzkl.platform.plugin.bi.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import com.newzkl.platform.plugin.bi.model.res.platform.PlatformHomePageRes;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * 知链数据展示策略数据类型枚举
 *
 * <p>数字底座首页可配置演示增长的 15 个数据类型, 与 {@link PlatformHomePageRes}
 * 展示字段一一对应; writer 直连 setter 完成展示值叠加, 避免字符串映射漂移</p>
 */
@Getter
@AllArgsConstructor
public enum HomePageTypeEnum {
    /** 接入经营主体数 */
    PARTICIPANT("接入经营主体", Block.TOP,
            PlatformHomePageRes::getParticipantCount, PlatformHomePageRes::setParticipantCount),
    /** 汇聚业务记录数 */
    AGGREGATE_RECORD("汇聚业务记录", Block.TOP,
            PlatformHomePageRes::getAggregateRecordCount, PlatformHomePageRes::setAggregateRecordCount),
    /** 成功存证事件数 */
    EVIDENCE("成功存证事件", Block.TOP,
            PlatformHomePageRes::getEvidenceCount, PlatformHomePageRes::setEvidenceCount),
    /** 数字门店开通数 */
    STORE_OPEN("数字门店开通", Block.BOTTOM,
            PlatformHomePageRes::getStoreOpenCount, PlatformHomePageRes::setStoreOpenCount),
    /** 门店所有权开通数 */
    STORE_OWNERSHIP("门店所有权开通", Block.BOTTOM,
            PlatformHomePageRes::getStoreOwnershipOpenCount, PlatformHomePageRes::setStoreOwnershipOpenCount),
    /** 数据资源持有权开通数 */
    DATA_RESOURCE("数据资源有权开通", Block.BOTTOM,
            PlatformHomePageRes::getDataResourceOpenCount, PlatformHomePageRes::setDataResourceOpenCount),
    /** 订单与支付记录数 */
    ORDER_PAY("订单与支付", Block.BOTTOM,
            PlatformHomePageRes::getOrderPayCount, PlatformHomePageRes::setOrderPayCount),
    /** 商品与内容记录数 */
    GOODS_CONTENT("商品与内容", Block.BOTTOM,
            PlatformHomePageRes::getGoodsContentCount, PlatformHomePageRes::setGoodsContentCount),
    /** 物流与履约记录数 */
    LOGISTICS("物流与履约", Block.BOTTOM,
            PlatformHomePageRes::getLogisticsCount, PlatformHomePageRes::setLogisticsCount),
    /** AI 创作记录数 */
    AI_CREATION("AI创作记录", Block.BOTTOM,
            PlatformHomePageRes::getAiCreationCount, PlatformHomePageRes::setAiCreationCount),
    /** 行为与可信服务记录数 */
    BEHAVIOR("行为与可信服务", Block.BOTTOM,
            PlatformHomePageRes::getBehaviorEvidenceCount, PlatformHomePageRes::setBehaviorEvidenceCount),
    /** 多源接入数(与接入经营主体同口径) */
    MULTI_SOURCE("多源接入", Block.FOOTER,
            PlatformHomePageRes::getMultiSourceCount, PlatformHomePageRes::setMultiSourceCount),
    /** 数据治理记录数 */
    GOVERNANCE("数据治理", Block.FOOTER,
            PlatformHomePageRes::getGovernanceCount, PlatformHomePageRes::setGovernanceCount),
    /** 证书数据数 */
    CERT_DATA("证书数据", Block.FOOTER,
            PlatformHomePageRes::getCertDataCount, PlatformHomePageRes::setCertDataCount),
    /** 链上核验次数 */
    ONCHAIN_VERIFY("链上核验", Block.FOOTER,
            PlatformHomePageRes::getVerifyCount, PlatformHomePageRes::setVerifyCount);

    /** 配置页展示名 */
    private final String label;
    /** 所属块 */
    private final Block block;
    /** 真实值读取器 */
    private final Function<PlatformHomePageRes, Long> reader;
    /** 展示值写入器: (展示 Res, 叠加后展示值) */
    private final BiConsumer<PlatformHomePageRes, Long> writer;

    /**
     * 全部策略块, 按页面区域从上到下
     *
     * @return 策略块列表
     */
    public static List<Block> blocks() {
        return List.of(Block.TOP, Block.BOTTOM, Block.FOOTER);
    }

    /**
     * 知链数据展示策略块枚举
     *
     * <p>页面区域从上到下三块, code 即落库存储码(bi_blockchain_home_page_strategy / bi_blockchain_home_page_block_config 的 block 列)</p>
     */
    @Getter
    @AllArgsConstructor
    public enum Block implements IEnum<String> {
        /** 页面上部块 */
        TOP("TOP", "页面上部"),
        /** 页面下部块 */
        BOTTOM("BOTTOM", "页面下部"),
        /** 页面底部块(数据汇聚于可信交换) */
        FOOTER("FOOTER", "页面底部"),
        ;
        @JsonValue
        @EnumValue
        private final String code;
        private final String value;
    }

    /**
     * 按存储码反查
     *
     * @param code 存储码(name)
     * @return 数据类型, 无匹配返回 null
     */
    public static HomePageTypeEnum getByCode(String code) {
        for (HomePageTypeEnum type : values()) {
            if (type.name().equals(code)) {
                return type;
            }
        }
        return null;
    }
}
