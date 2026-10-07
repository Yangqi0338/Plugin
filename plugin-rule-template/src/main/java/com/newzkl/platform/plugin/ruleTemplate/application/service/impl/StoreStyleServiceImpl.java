package com.newzkl.platform.plugin.ruleTemplate.application.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreRepository;
import com.newzkl.platform.base.biz.store.model.store.entity.StoreDTO;
import com.newzkl.platform.base.biz.store.model.store.entity.StoreStyleInfo;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.application.service.StoreStyleService;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.ModelShopRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.ModelShopDomain;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StoreStyleDomain;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StoreStyleQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StoreStyleUpdateReq;
import com.newzkl.platform.plugin.ruleTemplate.model.res.ModelShopStyleRes;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleRes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    private final ModelShopDomain modelShopDomain;
    private final ModelShopRepository modelShopRepository;
    private final StoreRepository storeRepository;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String copyStyle(String sourceStyleCode) {
        StoreStyleDTO sourceStyle = storeStyleDomain.getByStyleCode(sourceStyleCode);
        if (sourceStyle == null) {
            throw new PlatformException(-1, "源样式不存在");
        }
        StoreStyleDTO newStyle = storeStyleDomain.copyStyle(sourceStyleCode);
        log.info("复制样式成功，源样式编码：{}，新样式编码：{}", sourceStyleCode, newStyle.getStyleCode());
        return newStyle.getStyleCode();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteStyle(String styleCode) {
        StoreStyleDTO storeStyle = storeStyleDomain.getByStyleCode(styleCode);
        if (storeStyle == null) {
            throw new PlatformException(-1, "样式不存在");
        }
        // 只能删除禁用状态的样式
        if (storeStyle.getState() != StoreStyleEnum.State.DISABLE) {
            throw new PlatformException(BaseErrorCode.PARAM, "只能删除禁用状态的样式");
        }
        storeStyleDomain.deleteCopyStyle(styleCode);
        log.info("删除样式成功，样式编码：{}", styleCode);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void useStyle(String styleCode) {
        StoreDTO store = storeRepository.store(SecurityUtils.getAccountId());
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
        query.setCreatorId(storeStyle.getCreatorId());
        query.setClient(storeStyle.getClient());
        query.setState(StoreStyleEnum.State.ACTIVE);
        Page<StoreStyleRes> page = storeStyleDomain.storeStylePage(query);
        for (StoreStyleRes res : page.getRecords()) {
            if (!res.getStyleCode().equals(styleCode)) {
                // 把另一个 active 改为 enable
                StoreStyleUpdateReq downReq = new StoreStyleUpdateReq();
                downReq.setStyleCode(res.getStyleCode());
                downReq.setState(StoreStyleEnum.State.ENABLE);
                storeStyleDomain.updateByCode(downReq);
                // 维护样板店使用门店数
                modelShopRepository.incrementNum(res.getModelShopId(), 0, -1);
            }
        }
        // 把当前样式改为 active
        StoreStyleUpdateReq upReq = new StoreStyleUpdateReq();
        upReq.setStyleCode(styleCode);
        upReq.setState(StoreStyleEnum.State.ACTIVE);
        storeStyleDomain.updateByCode(upReq);
        // 维护样板店使用门店数
        if (storeStyle.getModelShopId() != null) {
            modelShopRepository.incrementNum(storeStyle.getModelShopId(), 0, 1);
        }
        store.setStyleCode(storeStyle.getStyleCode());
        store.setStyleInfo(TransferUtils.transfer(storeStyle, StoreStyleInfo::new));
        storeRepository.storeEdit(store);
        log.info("使用样式成功，样式编码：{}", styleCode);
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
        query.setState(StoreStyleEnum.State.DEFAULT);
        Page<StoreStyleRes> page = storeStyleDomain.storeStylePage(query);
        for (StoreStyleRes res : page.getRecords()) {
            if (!res.getStyleCode().equals(styleCode)) {
                // 把另一个 default 改为 enable
                StoreStyleUpdateReq downReq = new StoreStyleUpdateReq();
                downReq.setStyleCode(res.getStyleCode());
                downReq.setState(StoreStyleEnum.State.ENABLE);
                storeStyleDomain.updateByCode(downReq);
            }
        }
        // 把当前样式改为 default
        StoreStyleUpdateReq upReq = new StoreStyleUpdateReq();
        upReq.setStyleCode(styleCode);
        upReq.setState(StoreStyleEnum.State.DEFAULT);
        storeStyleDomain.updateByCode(upReq);
        log.info("设置默认样式成功，样式编码：{}", styleCode);
    }

    @Override
    public List<ModelShopStyleRes> queryStoreStyleList(StoreStyleQuery query) {
        //fixme 临时返回空列表
        return List.of();
    }

    @Override
    public StoreStyleDTO getModelShopStyle(Long accountId) {
//        String styleCode = null;
//        Long storeId = null;
//        if (SecurityUtils.getClient() == AccountEnum.Client.USER) {
//            // 其他端: 取账户绑定的默认门店
//            storeId = storeAccountDomain.getDefultStoreId(accountId);
//        } else if (SecurityUtils.getClient() == AccountEnum.Client.CHANNEL) {
//            storeId = accountId;
//        }
//        if (storeId != null) {
//            StoreDTO store = storeDomain.store(storeId);
//            if (store != null) {
//                styleCode = store.getStyleCode();
//            }
//        }
//        return storeStyleDomain.getDefaultStyle(styleCode);
        //fixme 临时返回 null
        return null;
    }

    //fixme 临时注释
//    @Override
//    public StoreStyleDTO getModelShopStyle() {
//        return storeStyleDomain.getDefaultStyle(null);
//    }
}