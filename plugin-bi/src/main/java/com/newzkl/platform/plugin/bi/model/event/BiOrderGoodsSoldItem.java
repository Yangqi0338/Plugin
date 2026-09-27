package com.newzkl.platform.plugin.bi.model.event;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 订单商品售出明细行(BI 侧镜像)
 *
 * <p>一行 = 一个 SKU 订单行: 商品+归属供应商+数量+金额, 归属渠道商取事件头的 {@code channelId}</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BiOrderGoodsSoldItem implements Serializable {

    /** SKU 订单行主键 */
    private Long skuOrderId;

    /** SKU 订单号 */
    private String skuOrderNo;

    /** 商品(SPU)主键 */
    private Long spuId;

    /** 商品(SKU)主键 */
    private Long skuId;

    /** 门店侧商品(SPU)主键 */
    private Long storeSpuId;

    /** 门店侧商品(SKU)主键 */
    private Long storeSkuId;

    /** 归属供应商账号 */
    private Long supplierId;

    /** 归属门店主键 */
    private Long storeId;

    /** 购买件数 */
    private Integer count;

    /** SKU 订单行状态
     * @ext 取 {@code OrderEnum.State#getCode()}
     */
    private Integer orderState;

    /** 商品渠道类型
     * @ext 取 {@code SpuEnum.ChannelType#getCode()}
     */
    private Integer spuChannelType;

    /** 货款额
     * @ext 供货方口径金额; 生产方负载为 Money, 反序列化按元解读
     */
    private Money supplierAmount;

    /** C 端付款金额
     * @ext 该行 C 端成交额口径金额(销售单价 × 件数)
     */
    private Money goodsAmount;

    /** 铺货额 */
    private Money storeAmount;

    /** 商品名称 */
    private String spuName;

    /** 商品主图 */
    private String spuImg;

    /** 规格名称 */
    private String skuName;

    /** 规格图 */
    private String skuImg;

    /** 归属市场主键列表
     * @ext 该行商品关联的市场快照(多市场全部携带, 由生产方下发); 未关联市场或反查失败时为空
     */
    private List<Long> marketIdList;
}