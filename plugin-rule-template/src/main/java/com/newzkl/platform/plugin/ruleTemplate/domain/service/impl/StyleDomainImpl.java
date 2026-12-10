package com.newzkl.platform.plugin.ruleTemplate.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.StoreApi;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleTemplateRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StyleRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StyleDomain;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleTemplateDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleGoodsDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.enums.StoreStyleTemplateEnum;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StyleQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StyleReq;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StyleUpdateReq;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StyleRes;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

/**
 * 样式领域服务实现，维护样式与模板编码关联，并校验编辑权限
 */
@Service
@RequiredArgsConstructor
public class StyleDomainImpl implements StyleDomain {
    /**
     * 样式持久化端口
     */
    private final StyleRepository styleRepository;

    /**
     * 所属模板及样式编码关联的持久化端口
     */
    private final StoreStyleTemplateRepository templateRepository;

    /**
     * 铺货记录与商品SPU映射端口
     */
    private final StoreApi storeApi;

    /**
     * {@inheritDoc}
     */
    @Override
    public Page<StyleRes> page(StyleQuery query) {
        // 检查模板编码非空
        ThrowsException.isTrue(StrUtil.isBlank(query.getTemplateCode()), BaseErrorCode.PARAM, "模板编码不能为空");

        // 检查模板存在
        StoreStyleTemplateDTO template = templateRepository.detail(query.getTemplateCode());
        ThrowsException.isTrue(template == null, BaseErrorCode.PARAM, "模板不存在");

        // 分页查模板下样式，并标记哪个是模板绑定的首页
        return TransferUtils.transferPage(styleRepository.page(query), StyleRes::new,
                (style, result) -> result.setIsHome(CommonEnum.YesOrNo.getByBool(
                        Objects.equals(style.getCode(), template.getStyleCode()))));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StyleDTO create(StyleReq req) {
        // 检查模板可编辑、页面类型非空
        StoreStyleTemplateDTO template = templateDetail(req.getTemplateCode());
        ThrowsException.isTrue(req.getPageType() == null, BaseErrorCode.PARAM, "页面类型不能为空");

        // 目标类型为个人中心页时校验模板下唯一
        checkMinePageUnique(template.getCode(), req.getPageType(), null);

        // 新建独立样式：清主键、绑定模板、置启用态，并由统一商品清单派生商品清单与SPU集合
        StyleDTO style = TransferUtils.transfer(req, StyleDTO::new);
        style.clear();
        style.setCode(null);
        style.setTemplateCode(template.getCode());
        style.setState(StoreStyleEnum.State.ENABLE);
        List<StyleGoodsDTO> goodsList = distinctGoodsList(style.getGoodsList());
        List<Long> goodsIds = goodsIdsOf(goodsList);
        style.setGoodsList(goodsList);
        style.setGoodsIdList(goodsIds);
        style.setSpuIdList(resolveSpuIds(goodsIds));
        style = styleRepository.create(style);

        // 新样式code追加进模板样式清单并保存
        List<String> codes = template.getStyleCodeList() == null
                ? new ArrayList<>()
                : new ArrayList<>(template.getStyleCodeList());
        if (!codes.contains(style.getCode())) {
            codes.add(style.getCode());
        }
        template.setStyleCodeList(codes);
        templateRepository.save(template);
        return style;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StyleDTO copy(StyleDTO source, String templateCode) {
        // 复制样式到目标模板：清主键、换模板编码、置启用态
        StyleDTO copy = TransferUtils.transfer(source, StyleDTO::new);
        copy.clear();
        copy.setTemplateCode(templateCode);
        copy.setPreviewImage(source.getPreviewImage());
        copy.setCode(null);
        copy.setState(StoreStyleEnum.State.ENABLE);
        return styleRepository.create(copy);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateByCode(StyleUpdateReq req) {
        // 检查样式存在
        StyleDTO old = styleRepository.detail(req.getCode());
        ThrowsException.isTrue(old == null, BaseErrorCode.PARAM, "样式不存在");

        // 目标类型为个人中心页时校验模板下唯一（排除自身，允许改出个人中心类型）
        checkMinePageUnique(old.getTemplateCode(), req.getPageType(), old.getCode());

        // 在用状态只由模板发布流程置位，请求里带过来的ACTIVE忽略
        if (req.getState() == StoreStyleEnum.State.ACTIVE) {
            req.setState(null);
        }

        // 按请求组装更新对象
        StyleDTO update = TransferUtils.transfer(req, StyleDTO::new);
        // 携带统一清单时全量替换并派生商品清单与SPU集合; 未携带则沿用既有清单与SPU集合
        if (req.getGoodsList() != null) {
            List<StyleGoodsDTO> goodsList = distinctGoodsList(req.getGoodsList());
            List<Long> goodsIds = goodsIdsOf(goodsList);
            update.setGoodsList(goodsList);
            update.setGoodsIdList(goodsIds);
            update.setSpuIdList(resolveSpuIds(goodsIds));
        }

        // 更新样式落库
        styleRepository.update(update);
    }

    /**
     * 校验模板下个人中心页唯一
     *
     * @param templateCode 模板编码
     * @param pageType 目标页面类型, 非 MINE_PAGE 跳过校验
     * @param excludeStyleCode 查重时排除的样式编码, 新建场景传 null
     */
    private void checkMinePageUnique(String templateCode, StoreStyleEnum.PageType pageType, String excludeStyleCode) {
        if (pageType != StoreStyleEnum.PageType.MINE_PAGE) {
            return;
        }
        StyleQuery query = new StyleQuery();
        query.setTemplateCode(templateCode);
        query.setPageType(pageType);
        List<StyleDTO> styles = styleRepository.page(query).getRecords();
        // 排除自身后仍存在个人中心页即冲突
        boolean exists = styles.stream().anyMatch(style -> !Objects.equals(style.getCode(), excludeStyleCode));
        ThrowsException.isTrue(exists, BaseErrorCode.PARAM, "该模板已有个人中心页");
    }

    /**
     * 统一商品清单去重 (按 appId + goodsId 保留首次出现)
     *
     * @param goodsList 统一商品清单, 可空
     * @return 去重后的清单, 入参为 null 返回 null
     */
    private List<StyleGoodsDTO> distinctGoodsList(List<StyleGoodsDTO> goodsList) {
        if (goodsList == null) {
            return null;
        }
        return new ArrayList<>(new LinkedHashSet<>(goodsList));
    }

    /**
     * 统一商品清单的商品 ID 集合 (去重保序)
     *
     * @param goodsList 统一商品清单, 可空
     * @return 商品 ID 集合, 无有效入参返回空列表
     */
    private List<Long> goodsIdsOf(List<StyleGoodsDTO> goodsList) {
        if (CollUtil.isEmpty(goodsList)) {
            return new ArrayList<>();
        }
        return goodsList.stream()
                .map(StyleGoodsDTO::getGoodsId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    /**
     * 按当前渠道商把铺货记录解析为商品SPU集合
     *
     * @param goodsIdList 铺货记录ID集合, 可为空
     * @return SPU集合, 无有效入参返回空列表
     */
    private List<Long> resolveSpuIds(List<Long> goodsIdList) {
        if (CollUtil.isEmpty(goodsIdList)) {
            return new ArrayList<>();
        }
        Long channelId = SecurityUtils.getAccountId();
        if (channelId == null) {
            return new ArrayList<>();
        }
        return storeApi.spuIdsByGoodsIds(channelId, goodsIdList);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(String styleCode) {
        // 检查样式存在
        StyleDTO style = styleRepository.detail(styleCode);
        ThrowsException.isTrue(style == null, BaseErrorCode.PARAM, "样式不存在");

        // 检查样式所属模板可编辑，且该样式不是模板绑定的默认首页
        StoreStyleTemplateDTO template = templateDetail(style.getTemplateCode());
        ThrowsException.isTrue(Objects.equals(template.getStyleCode(), styleCode), BaseErrorCode.PARAM, "默认首页不能删除");

        // 按样式编码加模板编码删除，检查是否真删到记录
        StyleQuery query = new StyleQuery();
        query.setCode(styleCode);
        query.setTemplateCode(template.getCode());
        ThrowsException.isTrue(styleRepository.delete(query) <= 0, BaseErrorCode.PARAM, "样式不存在");

        // 从模板样式清单移除该样式并保存
        List<String> codes = template.getStyleCodeList() == null
                ? new ArrayList<>()
                : new ArrayList<>(template.getStyleCodeList());
        codes.remove(styleCode);
        template.setStyleCodeList(codes);
        templateRepository.save(template);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public StyleDTO getActiveStyle(String styleCode) {
        if (StrUtil.isBlank(styleCode)) {
            return null;
        }
        StyleQuery query = new StyleQuery();
        query.setCode(styleCode);
        query.setState(StoreStyleEnum.State.ACTIVE);

        return adaptLegacyGoodsList(styleRepository.detail(query));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public StyleDTO detail(String styleCode) {
        return adaptLegacyGoodsList(styleRepository.detail(styleCode));
    }

    /**
     * 一期存量样式兜底 (详情读取时补统一清单)
     *
     * @param style 样式, 可空
     * @return 补齐统一清单后的样式
     */
    private StyleDTO adaptLegacyGoodsList(StyleDTO style) {
        if (style == null || style.getGoodsList() != null || CollUtil.isEmpty(style.getGoodsIdList())) {
            return style;
        }
        List<StyleGoodsDTO> goodsList = style.getGoodsIdList().stream().map(goodsId -> {
            StyleGoodsDTO item = new StyleGoodsDTO();
            item.setGoodsId(goodsId);
            return item;
        }).toList();
        style.setGoodsList(goodsList);
        return style;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setHomeStyle(String styleCode) {
        // 检查样式存在且为首页样式
        StyleDTO style = styleRepository.detail(styleCode);
        ThrowsException.isTrue(style == null, BaseErrorCode.PARAM, "样式不存在");
        ThrowsException.isTrue(style.getPageType() != StoreStyleEnum.PageType.HOME_PAGE, BaseErrorCode.PARAM, "仅首页样式可设为默认");

        // 检查样式确实在该模板的样式清单内
        StoreStyleTemplateDTO template = templateRepository.detail(style.getTemplateCode());
        ThrowsException.isTrue(template.getStyleCodeList() == null
                || !template.getStyleCodeList().contains(styleCode), BaseErrorCode.PARAM, "样式不在模板列表中");

        // 首页有变化才切换，原首页若在用则降为启用态
        if (!Objects.equals(template.getStyleCode(), styleCode)) {
            StyleDTO old = styleRepository.detail(template.getStyleCode());
            if (old != null && old.getState() == StoreStyleEnum.State.ACTIVE) {
                old.setState(StoreStyleEnum.State.ENABLE);
                styleRepository.update(old);
            }

            // 模板改绑新首页并保存
            template.setStyleCode(styleCode);
            templateRepository.save(template);
        }
    }

    /**
     * 读取并校验模板存在、非样板店快照且归当前账号所有
     *
     * @param templateCode 待校验的模板主键
     * @return 可由当前账号编辑的模板
     */
    private StoreStyleTemplateDTO templateDetail(String templateCode) {
        StoreStyleTemplateDTO template = templateRepository.detail(templateCode);
        ThrowsException.isTrue(template == null, BaseErrorCode.PARAM, "模板不存在");
        ThrowsException.isTrue(template.getType() == StoreStyleTemplateEnum.Type.MODEL_SHOP, BaseErrorCode.PARAM, "样板店快照不可编辑");
        return template;
    }

}
