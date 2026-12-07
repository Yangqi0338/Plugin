package com.newzkl.platform.plugin.ruleTemplate.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.mybatis.handler.NumberCommaListTypeHandler;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCode;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleActivityGoodsDTO;

import lombok.Data;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

import java.util.List;

/**
 * 门店样式领域对象
 */
@Data
@TableName(autoResultMap = true)
public class StyleDO extends BaseDO {

    /**
     * 样式code
     */
    @Index
    @BusinessCode(BusinessType.STORE_STYLE)
    private String code;

    /**
     * 样式名称
     */
    private String name;

    /**
     * 主色
     */
    @Index
    private String essentialColour;

    /**
     * 辅色
     */
    private String auxiliaryColor;

    /**
     * 状态
     */
    private StoreStyleEnum.State state;

    /**
     * 页面类型
     */
    private StoreStyleEnum.PageType pageType;

    /**
     * 样式内容
     */
    @ColumnType(value = MysqlTypeConstant.TEXT)
    private String styleContent;

    /**
     * 商品id集合, 存库逗号拼接, 取出自动解码为 List
     */
    @TableField(typeHandler = NumberCommaListTypeHandler.class)
    private List<Long> goodsIdList;

    /**
     * 商品spu id集合, 存库逗号拼接, 取出自动解码为 List
     */
    @TableField(typeHandler = NumberCommaListTypeHandler.class)
    private List<Long> spuIdList;

    /**
     * 应用级卡片上下文
     * @ext JSON 列 [{appId, goodsId}]: 应用市场活动卡片, 同一商品多应用并存; 为空表示未配置
     */
    @JsonSerializable
    @ColumnType(value = MysqlTypeConstant.TEXT)
    private List<StyleActivityGoodsDTO> activityGoodsList;

    /**
     * 预览图
     */
    private String previewImage;

    /**
     * 所属模板编码
     */
    private String templateCode;
}