package com.newzkl.platform.plugin.ruleTemplate.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.mybatis.handler.CharSequenceCommaListTypeHandler;
import com.newzkl.platform.base.common.core.mybatis.handler.NumberCommaListTypeHandler;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCode;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

import lombok.Data;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;
import org.dromara.mpe.autofill.annotation.DefaultValue;

import java.util.List;

/**
 * 门店样式领域对象
 */
@Data
@TableName(autoResultMap = true)
public class StoreStyleDO extends BaseDO {

    /**
     * 样式code
     */
    @Index
    @BusinessCode(BusinessType.STORE_STYLE)
    private String styleCode;

    /**
     * 样式名称
     */
    private String styleName;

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
     * 描述
     */
    private String packageDescribe;

    /**
     * 状态
     */
    private StoreStyleEnum.State state;

    /**
     * 数据端
     */
    private AccountEnum.Client client;

    /**
     * 是否是样板店
     */
    @DefaultValue("0")
    private CommonEnum.YesOrNo isModelShop;

    /**
     * 样板店ID
     */
    private Long modelShopId;

    /**
     * 样板店名称
     */
    private String modelShopName;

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
     * 商品id集合, 存库逗号拼接(goods_id_list_str), 取出自动解码为 List
     */
    @TableField(value = "goods_id_list_str", typeHandler = NumberCommaListTypeHandler.class)
    private List<Long> goodsIdList;

    /**
     * 页面路由id集合(app_page.id), 存库逗号拼接(page_route_id_list_str), 取出自动解码为 List
     */
    @TableField(value = "page_route_id_list_str", typeHandler = NumberCommaListTypeHandler.class)
    private List<Long> pageRouteIdList;

    /**
     * 页面样式code集合, 存库逗号拼接(page_style_code_list_str), 取出自动解码为 List
     */
    @TableField(value = "page_style_code_list_str", typeHandler = CharSequenceCommaListTypeHandler.class)
    private List<String> pageStyleCodeList;

    /**
     * 预览图
     */
    private String previewImage;

}
