package com.newzkl.platform.plugin.ruleTemplate.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.mybatis.handler.NumberCommaListTypeHandler;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCode;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleGoodsDTO;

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
     * @ext 由 goodsList 的 goodsId 去重保序派生; 列类型放宽避免混排商品数增长后超长
     */
    @TableField(typeHandler = NumberCommaListTypeHandler.class)
    @ColumnType(value = MysqlTypeConstant.TEXT)
    private List<Long> goodsIdList;

    /**
     * 商品spu id集合, 存库逗号拼接, 取出自动解码为 List
     * @ext 由 goodsIdList 按当前渠道商铺货口径派生; 列类型放宽避免商品数增长后超长
     */
    @TableField(typeHandler = NumberCommaListTypeHandler.class)
    @ColumnType(value = MysqlTypeConstant.TEXT)
    private List<Long> spuIdList;

    /**
     * 统一商品清单
     * @ext JSON 列 [{goodsId, appId?}]: appId 空=普通商品, 非空=应用市场活动卡片;
     *      同一商品多来源按多条并存, 商品清单与SPU集合由它派生
     */
    @JsonSerializable
    @ColumnType(value = MysqlTypeConstant.TEXT)
    private List<StyleGoodsDTO> goodsList;

    /**
     * 预览图
     */
    private String previewImage;

    /**
     * 所属模板编码
     */
    private String templateCode;
}