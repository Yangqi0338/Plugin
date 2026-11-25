package com.newzkl.platform.plugin.openapi.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.facade.AccountFacade;
import com.newzkl.platform.base.biz.account.facade.model.AccountRpcQuery;
import com.newzkl.platform.base.biz.goods.facade.GoodsTagFacade;
import com.newzkl.platform.base.biz.goods.facade.model.GoodsTagsRpcQuery;
import com.newzkl.platform.base.common.ddd.facade.AccountRpcVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuDetailVO;
import com.newzkl.platform.base.common.ddd.facade.SelectListApiReq;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.ddd.model.vo.DisplayTagVO;
import com.newzkl.platform.base.common.ddd.model.vo.SpuTagsVO;
import com.newzkl.platform.plugin.openapi.application.service.OpenApiGoodsTagService;
import com.newzkl.platform.plugin.openapi.domain.adapt.api.GoodsTagApi;
import com.newzkl.platform.plugin.openapi.domain.adapt.api.GoodsApi;
import com.newzkl.platform.plugin.openapi.application.service.impl.GoodsServiceImpl;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.plugin.openapi.model.constants.Constants;
import com.newzkl.platform.plugin.openapi.model.util.DeveloperContextUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OpenApiGoodsTagTest {
    private final AccountFacade accounts = mock(AccountFacade.class);
    private final GoodsTagFacade tags = mock(GoodsTagFacade.class);
    private final GoodsTagApiImpl api = new GoodsTagApiImpl();

    OpenApiGoodsTagTest() {
        ReflectionTestUtils.setField(api, "accountFacade", accounts);
        ReflectionTestUtils.setField(api, "goodsTagFacade", tags);
    }

    @AfterEach
    void clearContext() {
        DeveloperContextUtil.remove();
    }

    @Test
    void verifiedAccountUsesServerClientAndExactIdentityInsteadOfOtherRoles() {
        DeveloperContextUtil.set(Constants.ACCOUNT_ID, "42");
        account(AccountEnum.Client.USER, "1000,1002");
        assertEquals(AccountEnum.Identity.MEMBER, api.viewerIdentity(42L));
        account(AccountEnum.Client.CHANNEL, "1000,1002");
        assertEquals(AccountEnum.Identity.CHANNEL, api.viewerIdentity(42L));
        account(AccountEnum.Client.ADMIN, "1,2");
        assertNull(api.viewerIdentity(42L));
        account(AccountEnum.Client.CHANNEL, "11002");
        assertNull(api.viewerIdentity(42L));
    }

    @Test
    void missingOrMismatchedVerifiedAccountCannotReadLabels() {
        assertTrue(api.current(42L, List.of(1L)).isEmpty());
        DeveloperContextUtil.set(Constants.ACCOUNT_ID, "43");
        assertNull(api.viewerIdentity(42L));
        verifyNoInteractions(accounts, tags);
    }

    @Test
    void batchUsesTrustedIdentityAndDisabledAccountGetsNothing() {
        DeveloperContextUtil.set(Constants.ACCOUNT_ID, "42");
        AccountRpcVO account = account(AccountEnum.Client.CHANNEL, "1002");
        when(tags.current(any())).thenReturn(List.of());
        api.current(42L, List.of(1L, 1L, 2L));
        verify(tags).current(argThat(query -> query.getSpuIds().equals(List.of(1L, 2L))
                && query.getIdentityCode().equals(1002L)));
        account.setState(AccountEnum.State.DISABLE);
        assertNull(api.viewerIdentity(42L));
    }

    private AccountRpcVO account(AccountEnum.Client client, String identities) {
        AccountRpcVO account = new AccountRpcVO();
        account.setId(42L);
        account.setState(AccountEnum.State.ENABLE);
        account.setClient(client);
        account.setIdentityList(identities);
        when(accounts.accountInfo(any(AccountRpcQuery.class))).thenReturn(account);
        return account;
    }

    @Test
    void responseEnrichmentBatchesAndClearsOldTagsOnReadFailure() {
        GoodsTagApi port = mock(GoodsTagApi.class);
        OpenApiGoodsTagService service = new OpenApiGoodsTagService(port);
        ApiSpuVO first = new ApiSpuVO();
        first.setId(1L);
        ApiSpuVO second = new ApiSpuVO();
        second.setId(1L);
        DisplayTagVO tag = new DisplayTagVO("NEW_PRODUCT", null);
        when(port.current(42L, List.of(1L)))
                .thenReturn(List.of(new SpuTagsVO(1L, List.of(tag))))
                .thenThrow(new IllegalStateException("injected tag read failure"));
        List<ApiSpuVO> items = List.of(first, second);
        service.fill(items, 42L, ApiSpuVO::getId, ApiSpuVO::setTags);
        assertEquals(List.of(tag), first.getTags());
        assertEquals(first.getTags(), second.getTags());
        service.fill(items, 42L, ApiSpuVO::getId, ApiSpuVO::setTags);
        assertTrue(first.getTags().isEmpty());
        assertEquals(1L, first.getId());
        service.fill(List.<ApiSpuVO>of(), 42L, ApiSpuVO::getId, ApiSpuVO::setTags);
        verify(port, times(2)).current(42L, List.of(1L));
    }

    @Test
    void allFourGoodsEntrypointsUseTheTrustedReaderAfterOriginalAccountQueries() {
        GoodsApi goods = mock(GoodsApi.class);
        GoodsTagApi port = mock(GoodsTagApi.class);
        GoodsServiceImpl service = new GoodsServiceImpl(goods);
        ReflectionTestUtils.setField(service, "tagService", new OpenApiGoodsTagService(port));
        ApiSpuVO spu = new ApiSpuVO();
        spu.setId(8L);
        ApiSpuDetailVO detail = new ApiSpuDetailVO();
        detail.setSpu(spu);
        ApiSpuVO selectedSpu = new ApiSpuVO();
        selectedSpu.setId(800L);
        ApiSpuDetailVO selectedDetail = new ApiSpuDetailVO();
        selectedDetail.setSpu(selectedSpu);
        GoodsApi.SelectedGoods selected = new GoodsApi.SelectedGoods(8L, selectedDetail);
        Page<GoodsApi.SelectedGoods> selections = new Page<>();
        selections.setRecords(List.of(selected));
        SelectListApiReq request = new SelectListApiReq();
        when(goods.selectList(42L, request)).thenReturn(selections);
        when(goods.selectDetail(42L, 800L)).thenReturn(selected);
        when(goods.spuList(42L, List.of(8L))).thenReturn(List.of(spu));
        when(goods.spuDetail(42L, 8L)).thenReturn(detail);
        when(port.current(eq(42L), eq(List.of(8L)))).thenReturn(List.of());
        assertEquals(800L, service.selectList(42L, request).getRecords().getFirst().getSpu().getId());
        assertEquals(800L, service.selectDetail(42L, 800L).getSpu().getId());
        service.spuList(42L, List.of(8L));
        service.spuDetail(42L, 8L);
        verify(port, times(4)).current(42L, List.of(8L));
        when(goods.spuDetail(42L, 8L)).thenThrow(new IllegalArgumentException("original scope denied"));
        assertThrows(IllegalArgumentException.class, () -> service.spuDetail(42L, 8L));
        verifyNoMoreInteractions(port);
    }
}
