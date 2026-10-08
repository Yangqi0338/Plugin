package com.newzkl.platform.plugin.ruleTemplate.application.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.facade.GoodsSeatFacade;
import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreAccountDomain;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreDomain;
import com.newzkl.platform.base.biz.store.model.store.entity.StoreDTO;
import com.newzkl.platform.base.biz.store.model.store.req.StoreReq;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.application.service.StoreStyleService;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.ModelShopRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.AppPageDomain;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StoreStyleDomain;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.AppPageDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.ModelShopDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StoreStyleReq;
import com.newzkl.platform.plugin.ruleTemplate.model.res.AppPageRes;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

/**
 * 门店样式应用服务实现
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class StoreStyleServiceImpl implements StoreStyleService {

    private final StoreStyleDomain storeStyleDomain;
    private final StoreDomain storeDomain;
    private final StoreAccountDomain storeAccountDomain;
    private final AppPageDomain appPageDomain;
    private final ModelShopRepository modelShopRepository;
    private final StoreGoodsFacade storeGoodsFacade;
    private final GoodsSeatFacade goodsSeatFacade;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void create(StoreStyleReq req) {
        StoreStyleDTO storeStyleDTO = storeStyleDomain.create(req);
        // 带样板店创建: 复制样板店铺货行上架 + 扣商品位(2026-09-28 用户裁定, 原 useStyle 时机移此)
        if (req.getModelShopId() != null) {
            copyModelShopGoodsOnCreate(req, storeStyleDTO.getStyleCode());
        }
        log.info("创建样式成功，样式编码：{}", storeStyleDTO.getStyleCode());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void useStyle(String styleCode) {
        StoreDTO store = storeDomain.store(SecurityUtils.getAccountId());
        if (store == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "无门店，请注册渠道商或购买数智门店");
        }
        StoreStyleDTO storeStyle = storeStyleDomain.getByStyleCode(styleCode);
        if (storeStyle == null) {
            throw new PlatformException(-1, "样式不存在");
        }
        // useStyle 只能是 enable 的数据
        if (storeStyle.getState() == StoreStyleEnum.State.DISABLE) {
            throw new PlatformException(BaseErrorCode.PARAM, "只能使用启用状态的样式");
        }
        // 把同一个 creatorId + client 下另一个 active 的数据改为 enable
        StoreStyleQuery query = new StoreStyleQuery();
        query.resetQueryList();
        query.setCreatorId(storeStyle.getCreatorId());
        query.setClient(storeStyle.getClient());
        query.setState(StoreStyleEnum.State.ACTIVE);
        Page<StoreStyleRes> page = storeStyleDomain.storeStylePage(query);
        for (StoreStyleRes res : page.getRecords()) {
            if (!res.getStyleCode().equals(styleCode)) {
                // 把另一个 active 改为 enable
                StoreStyleReq downReq = new StoreStyleReq();
                downReq.setStyleCode(res.getStyleCode());
                downReq.setState(StoreStyleEnum.State.ENABLE);
                storeStyleDomain.updateByCode(downReq);
            }
        }
        // 把当前样式改为 active
        StoreStyleReq upReq = new StoreStyleReq();
        upReq.setStyleCode(styleCode);
        upReq.setState(StoreStyleEnum.State.ACTIVE);
        storeStyleDomain.updateByCode(upReq);
        // 维护样板店使用门店数
        if (storeStyle.getModelShopId() != null) {
            modelShopRepository.incrementNum(storeStyle.getModelShopId(), 0, 1);
        }
        StoreReq storeReq = new StoreReq();
        storeReq.setId(store.getId());
        storeReq.setStyleCode(storeStyle.getStyleCode());
        storeDomain.storeSave(storeReq);
        log.info("使用样式成功，样式编码：{}", styleCode);
    }

    /**
     * 创建带样板店样式时选品落地(源行 = 样板店渠道铺货行)
     *
     * <p>商品清单取 storeStyle 自身 goodsIdList, channelId=样式创建人(即渠道商),
     * 源渠道 modelShopChannelId=样板店 ModelStyleInfo.channelId;
     * 商品位扣减走 biz-finance(R41 链路经 facade), 铺货复制走 biz-market(直接上架),
     * 先扣位再复制, 不足报错同事务整体回滚</p>
     */
    private void copyModelShopGoodsOnCreate(StoreStyleReq req, String styleCode) {
        if (CollUtil.isEmpty(req.getGoodsIdList())) {
            return;
        }
        ModelShopDTO modelShop = modelShopRepository.detail(req.getModelShopId());
        Long modelShopChannelId = modelShop.getCreatorId();
        Long channelId = SecurityUtils.getAccountId();
        if (channelId == null) {
            log.warn("create 选品复制跳过: 创建人为空, styleCode={}", styleCode);
            return;
        }
        List<Long> waitCopy = storeGoodsFacade.filterNotDistributedGoodsIds(channelId, req.getGoodsIdList());
        if (CollUtil.isEmpty(waitCopy)) {
            return;
        }
        // 先扣商品位(不足报错整体回滚)再复制上架
        goodsSeatFacade.channelSubGoodsSeat(channelId, waitCopy.size(), styleCode);
        int added = storeGoodsFacade.copyModelShopGoods(modelShopChannelId, channelId, waitCopy);
        log.info("create 选品复制完成, styleCode={}, 新增铺货 {} 条", styleCode, added);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setDefaultStyle(String styleCode) {
        StoreStyleDTO storeStyle = storeStyleDomain.getByStyleCode(styleCode);
        if (storeStyle == null) {
            throw new PlatformException(-1, "样式不存在");
        }
        // 只能将自己创建的某个 enable 的设置为默认
        if (storeStyle.getState() != StoreStyleEnum.State.ENABLE) {
            throw new PlatformException(BaseErrorCode.PARAM, "只能将启用状态的样式设置为默认");
        }
        // 把另一个 default 的数据改为 enable（整个库里只有一个 default）
        StoreStyleQuery query = new StoreStyleQuery();
        query.resetQueryList();
        query.setState(StoreStyleEnum.State.DEFAULT);
        Page<StoreStyleRes> page = storeStyleDomain.storeStylePage(query);
        for (StoreStyleRes res : page.getRecords()) {
            if (!res.getStyleCode().equals(styleCode)) {
                // 把另一个 default 改为 enable
                StoreStyleReq downReq = new StoreStyleReq();
                downReq.setStyleCode(res.getStyleCode());
                downReq.setState(StoreStyleEnum.State.ENABLE);
                storeStyleDomain.updateByCode(downReq);
            }
        }
        // 把当前样式改为 default
        StoreStyleReq upReq = new StoreStyleReq();
        upReq.setStyleCode(styleCode);
        upReq.setState(StoreStyleEnum.State.DEFAULT);
        storeStyleDomain.updateByCode(upReq);
        log.info("设置默认样式成功，样式编码：{}", styleCode);
    }

    @Override
    public StoreStyleDTO getModelShopStyle(Long accountId) {
        String styleCode = null;
        Long storeId = null;
        if (SecurityUtils.getClient() == AccountEnum.Client.USER) {
            // 其他端: 取账户绑定的默认门店
            storeId = storeAccountDomain.getDefultStoreId(accountId);
        } else if (SecurityUtils.getClient() == AccountEnum.Client.CHANNEL) {
            storeId = accountId;
        }
        if (storeId != null) {
            StoreDTO store = storeDomain.store(storeId);
            if (store != null) {
                styleCode = store.getStyleCode();
            }
        }
        return storeStyleDomain.getDefaultStyle(styleCode);
    }

    @Override
    public List<AppPageRes> getPageRoutes(String styleCode) {
        StoreStyleDTO style = storeStyleDomain.getByStyleCode(styleCode);
        if (style == null || CollUtil.isEmpty(style.getPageRouteIdList())) {
            return Collections.emptyList();
        }
        List<AppPageDTO> pages = appPageDomain.listByIds(style.getPageRouteIdList());
        return TransferUtils.transfers(pages, AppPageRes.class);
    }
}
