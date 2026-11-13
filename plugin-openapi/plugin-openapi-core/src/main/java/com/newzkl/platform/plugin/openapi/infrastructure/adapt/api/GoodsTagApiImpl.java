package com.newzkl.platform.plugin.openapi.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.facade.AccountFacade;
import com.newzkl.platform.base.biz.account.facade.model.AccountRpcQuery;
import com.newzkl.platform.base.biz.goods.facade.GoodsTagFacade;
import com.newzkl.platform.base.biz.goods.facade.model.GoodsTagsRpcQuery;
import com.newzkl.platform.base.common.ddd.facade.AccountRpcVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.vo.SpuTagsVO;
import com.newzkl.platform.plugin.openapi.domain.adapt.api.GoodsTagApi;
import com.newzkl.platform.plugin.openapi.model.constants.Constants;
import com.newzkl.platform.plugin.openapi.model.util.DeveloperContextUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 开放平台标签授权适配
 */
@Component("openApiGoodsTagApi")
@Slf4j
public class GoodsTagApiImpl implements GoodsTagApi {
    @RpcReference
    private AccountFacade accountFacade;
    @RpcReference
    private GoodsTagFacade goodsTagFacade;

    @Override
    public AccountEnum.Identity viewerIdentity(Long accountId) {
        if (accountId == null || !accountId.toString().equals(DeveloperContextUtil.get(Constants.ACCOUNT_ID))) {
            return null;
        }
        try {
            AccountRpcQuery query = new AccountRpcQuery();
            query.setId(accountId);
            AccountRpcVO account = accountFacade.accountInfo(query);
            if (account == null || !accountId.equals(account.getId())
                    || account.getState() != AccountEnum.State.ENABLE || account.getClient() == null
                    || account.getIdentityList() == null) {
                return null;
            }
            Set<String> codes = Arrays.stream(account.getIdentityList().split(","))
                    .map(String::trim).collect(Collectors.toSet());
            List<AccountEnum.Identity> identities = Arrays.stream(AccountEnum.Identity.values())
                    .filter(identity -> identity.getClient() == account.getClient())
                    .filter(identity -> codes.contains(identity.getCodeStr())).toList();
            return identities.size() == 1 ? identities.getFirst() : null;
        } catch (RuntimeException exception) {
            log.error("开放平台标签身份解析失败 accountId={}", accountId, exception);
            return null;
        }
    }

    @Override
    public List<SpuTagsVO> current(Long accountId, List<Long> spuIds) {
        if (spuIds == null || spuIds.isEmpty()) {
            return List.of();
        }
        AccountEnum.Identity identity = viewerIdentity(accountId);
        if (identity == null) {
            return List.of();
        }
        GoodsTagsRpcQuery query = new GoodsTagsRpcQuery();
        query.setSpuIds(spuIds.stream().filter(Objects::nonNull).distinct().toList());
        if (query.getSpuIds().isEmpty()) {
            return List.of();
        }
        query.setIdentityCode(identity.getCode());
        return goodsTagFacade.current(query);
    }
}
