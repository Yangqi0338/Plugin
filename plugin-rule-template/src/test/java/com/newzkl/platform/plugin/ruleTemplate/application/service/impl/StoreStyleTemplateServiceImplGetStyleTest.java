package com.newzkl.platform.plugin.ruleTemplate.application.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.facade.model.StoreInfoRpcVO;
import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.StoreApi;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StyleRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleTemplateRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StoreStyleTemplateDomain;
import com.newzkl.platform.plugin.ruleTemplate.domain.service.StyleDomain;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleGoodsDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleTemplateDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.query.StyleQuery;
import com.newzkl.platform.plugin.ruleTemplate.model.res.StoreStyleAppDetailRes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 门店页面样式获取测试
 *
 * <p>锁定: getStyle 不传 pageType 保持原首页链路; 传 MINE_PAGE 按模板定位取个人中心页
 * (排除停用态), 绑定首页未发布时不返回个人中心页</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("门店页面样式获取")
class StoreStyleTemplateServiceImplGetStyleTest {

    /** 当前账号ID */
    private static final Long ACCOUNT_ID = 9001L;
    /** 默认门店ID */
    private static final Long STORE_ID = 8001L;
    /** 绑定首页样式编码 */
    private static final String HOME_CODE = "ST-HOME";
    /** 模板编码 */
    private static final String TEMPLATE_CODE = "TPL-1";
    /** 个人中心页编码 */
    private static final String MINE_CODE = "ST-MINE";
    /** 导航配置 */
    private static final String NAV_CONFIG = "{\"bar\":1}";

    @Mock
    private StyleDomain styleDomain;

    @Mock
    private StoreStyleTemplateDomain templateDomain;

    @Mock
    private StyleRepository styleRepository;

    @Mock
    private StoreStyleTemplateRepository templateRepository;

    @Mock
    private StoreApi storeApi;

    @Mock
    private LocalMessageApi localMessageApi;

    private StoreStyleTemplateServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new StoreStyleTemplateServiceImpl(
                styleDomain, templateDomain, styleRepository, templateRepository, storeApi, localMessageApi);
        SecurityContextHolder.set(TokenConstants.REQUEST_CLIENT, AccountEnum.Client.USER.getCode());
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.remove();
    }

    @Test
    @DisplayName("不传 pageType: 保持原首页链路")
    void shouldReturnHomeWhenPageTypeAbsent() {
        stubPublishedStore();

        StoreStyleAppDetailRes res = service.getStyle(ACCOUNT_ID, null);

        assertEquals(HOME_CODE, res.getStyleCode());
        verify(styleRepository, never()).page(any());
    }

    @Test
    @DisplayName("传非 MINE_PAGE 值: 同不传走首页")
    void shouldReturnHomeWhenPageTypeNotMine() {
        stubPublishedStore();

        StoreStyleAppDetailRes res = service.getStyle(ACCOUNT_ID, StoreStyleEnum.PageType.ACTIVE);

        assertEquals(HOME_CODE, res.getStyleCode());
    }

    @Test
    @DisplayName("传 MINE_PAGE: 返回模板下个人中心页, navConfig 取模板")
    void shouldReturnMinePageWhenExists() {
        stubPublishedStore();
        when(styleRepository.page(any())).thenReturn(pageOf(mineStyle()));

        StoreStyleAppDetailRes res = service.getStyle(ACCOUNT_ID, StoreStyleEnum.PageType.MINE_PAGE);

        assertEquals(MINE_CODE, res.getStyleCode());
        assertEquals(NAV_CONFIG, res.getNavConfig());
    }

    @Test
    @DisplayName("传 MINE_PAGE: 查询条件为模板编码+页面类型且排除停用态")
    void shouldQueryMinePageExcludingDisabled() {
        stubPublishedStore();
        when(styleRepository.page(any())).thenReturn(pageOf());

        service.getStyle(ACCOUNT_ID, StoreStyleEnum.PageType.MINE_PAGE);

        ArgumentCaptor<StyleQuery> captor = ArgumentCaptor.forClass(StyleQuery.class);
        verify(styleRepository).page(captor.capture());
        assertEquals(TEMPLATE_CODE, captor.getValue().getTemplateCode());
        assertEquals(StoreStyleEnum.PageType.MINE_PAGE, captor.getValue().getPageType());
        assertEquals(StoreStyleEnum.State.DISABLE, captor.getValue().getStateNot());
    }

    @Test
    @DisplayName("传 MINE_PAGE: 模板无个人中心页返回空")
    void shouldReturnNullWhenMinePageAbsent() {
        stubPublishedStore();
        when(styleRepository.page(any())).thenReturn(pageOf());

        assertNull(service.getStyle(ACCOUNT_ID, StoreStyleEnum.PageType.MINE_PAGE));
    }

    @Test
    @DisplayName("传 MINE_PAGE: 绑定首页未发布时不返回个人中心页")
    void shouldReturnNullWhenHomeNotPublished() {
        when(storeApi.defaultStoreId(ACCOUNT_ID)).thenReturn(STORE_ID);
        StoreInfoRpcVO store = new StoreInfoRpcVO();
        store.setStyleCode(HOME_CODE);
        when(storeApi.store(STORE_ID)).thenReturn(store);
        when(styleDomain.getActiveStyle(HOME_CODE)).thenReturn(null);

        assertNull(service.getStyle(ACCOUNT_ID, StoreStyleEnum.PageType.MINE_PAGE));
        verify(templateRepository, never()).page(any());
    }

    @Test
    @DisplayName("传 MINE_PAGE: 未绑定样式编码时兜底 DEFAULT 模板取个人中心页")
    void shouldFallbackToDefaultTemplateMinePage() {
        when(storeApi.defaultStoreId(ACCOUNT_ID)).thenReturn(STORE_ID);
        StoreInfoRpcVO store = new StoreInfoRpcVO();
        store.setStyleCode(null);
        when(storeApi.store(STORE_ID)).thenReturn(store);
        StoreStyleTemplateDTO defaultTemplate = template();
        when(templateRepository.page(any())).thenReturn(pageOf(defaultTemplate));
        when(styleRepository.page(any())).thenReturn(pageOf(mineStyle()));

        StoreStyleAppDetailRes res = service.getStyle(ACCOUNT_ID, StoreStyleEnum.PageType.MINE_PAGE);

        assertEquals(MINE_CODE, res.getStyleCode());
    }

    @Test
    @DisplayName("出参返回统一商品清单: 普通与多应用条目并存")
    void shouldCarryGoodsList() {
        stubPublishedStore();
        StyleDTO home = homeStyle();
        home.setGoodsList(List.of(goods(100L, null), goods(100L, 11L), goods(101L, 12L)));
        when(styleDomain.getActiveStyle(HOME_CODE)).thenReturn(home);

        StoreStyleAppDetailRes res = service.getStyle(ACCOUNT_ID, null);

        assertEquals(3, res.getGoodsList().size());
        assertNull(res.getGoodsList().get(0).getAppId());
        assertEquals(11L, res.getGoodsList().get(1).getAppId());
        assertEquals(101L, res.getGoodsList().get(2).getGoodsId());
    }

    @Test
    @DisplayName("缺少统一清单: 原样为空, 不做兜底转换")
    void shouldKeepGoodsListNullWhenAbsent() {
        stubPublishedStore();

        StoreStyleAppDetailRes res = service.getStyle(ACCOUNT_ID, null);

        assertNull(res.getGoodsList());
    }

    /**
     * 构建统一商品清单条目
     *
     * @param goodsId 铺货 SPU 行 ID
     * @param appId 应用ID, 可空
     * @return 清单条目
     */
    private static StyleGoodsDTO goods(Long goodsId, Long appId) {
        StyleGoodsDTO item = new StyleGoodsDTO();
        item.setGoodsId(goodsId);
        item.setAppId(appId);
        return item;
    }

    /**
     * 构建已发布门店及模板桩
     */
    private void stubPublishedStore() {
        when(storeApi.defaultStoreId(ACCOUNT_ID)).thenReturn(STORE_ID);
        StoreInfoRpcVO store = new StoreInfoRpcVO();
        store.setStyleCode(HOME_CODE);
        when(storeApi.store(STORE_ID)).thenReturn(store);
        when(styleDomain.getActiveStyle(HOME_CODE)).thenReturn(homeStyle());
        when(templateRepository.page(any())).thenReturn(pageOf(template()));
    }

    /**
     * 构建首页样式
     *
     * @return 样式
     */
    private static StyleDTO homeStyle() {
        StyleDTO style = new StyleDTO();
        style.setCode(HOME_CODE);
        style.setName("默认首页");
        style.setPageType(StoreStyleEnum.PageType.HOME_PAGE);
        return style;
    }

    /**
     * 构建个人中心样式
     *
     * @return 样式
     */
    private static StyleDTO mineStyle() {
        StyleDTO style = new StyleDTO();
        style.setCode(MINE_CODE);
        style.setName("个人中心");
        style.setPageType(StoreStyleEnum.PageType.MINE_PAGE);
        return style;
    }

    /**
     * 构建模板
     *
     * @return 模板
     */
    private static StoreStyleTemplateDTO template() {
        StoreStyleTemplateDTO template = new StoreStyleTemplateDTO();
        template.setCode(TEMPLATE_CODE);
        template.setStyleCode(HOME_CODE);
        template.setNavConfig(NAV_CONFIG);
        return template;
    }

    /**
     * 构建分页返回
     *
     * @param items 记录集合
     * @param <T> 记录类型
     * @return 分页
     */
    @SafeVarargs
    private static <T> Page<T> pageOf(T... items) {
        Page<T> page = new Page<>();
        page.setRecords(new ArrayList<>(List.of(items)));
        return page;
    }
}
