package com.newzkl.platform.plugin.ruleTemplate.domain.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.plugin.ruleTemplate.domain.adapt.api.StoreApi;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StyleRepository;
import com.newzkl.platform.plugin.ruleTemplate.domain.repository.StoreStyleTemplateRepository;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleTemplateDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StyleReq;
import com.newzkl.platform.plugin.ruleTemplate.model.req.StyleUpdateReq;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 个人中心页每模板唯一校验测试
 *
 * <p>锁定: create 与 updateByCode 改成 MINE_PAGE 时按模板查重, 改出 MINE_PAGE 不受限</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("个人中心页每模板唯一")
class StyleDomainImplMinePageUniqueTest {

    /** 模板编码 */
    private static final String TEMPLATE_CODE = "TPL-1";
    /** 样式编码 */
    private static final String STYLE_CODE = "ST-1";
    /** 已存在的个人中心页编码 */
    private static final String EXISTING_MINE_CODE = "ST-MINE-0";

    @Mock
    private StyleRepository styleRepository;

    @Mock
    private StoreStyleTemplateRepository templateRepository;

    @Mock
    private StoreApi storeApi;

    private StyleDomainImpl styleDomain;

    @BeforeEach
    void setUp() {
        styleDomain = new StyleDomainImpl(styleRepository, templateRepository, storeApi);
    }

    @Test
    @DisplayName("创建个人中心页: 模板已有同类型页时报错")
    void shouldRejectCreateWhenMinePageExists() {
        stubTemplate();
        when(styleRepository.page(any())).thenReturn(pageOf(mineStyle(EXISTING_MINE_CODE)));

        StyleReq req = new StyleReq();
        req.setTemplateCode(TEMPLATE_CODE);
        req.setName("个人中心");
        req.setPageType(StoreStyleEnum.PageType.MINE_PAGE);

        BusinessException exception = assertThrows(BusinessException.class, () -> styleDomain.create(req));
        assertTrue(exception.equalsCode(BaseErrorCode.PARAM));
        assertTrue(exception.getMessage().contains("该模板已有个人中心页"));
    }

    @Test
    @DisplayName("创建个人中心页: 无同类型页时成功")
    void shouldCreateWhenNoMinePage() {
        stubTemplate();
        when(styleRepository.page(any())).thenReturn(pageOf());
        when(styleRepository.create(any())).thenAnswer(invocation -> invocation.getArgument(0));

        StyleReq req = new StyleReq();
        req.setTemplateCode(TEMPLATE_CODE);
        req.setName("个人中心");
        req.setPageType(StoreStyleEnum.PageType.MINE_PAGE);

        assertDoesNotThrow(() -> styleDomain.create(req));
        verify(styleRepository).create(any());
    }

    @Test
    @DisplayName("改成个人中心页: 排除自身不误伤")
    void shouldAllowUpdateSelfAsMinePage() {
        StyleDTO old = mineStyle(STYLE_CODE);
        old.setTemplateCode(TEMPLATE_CODE);
        when(styleRepository.detail(STYLE_CODE)).thenReturn(old);
        when(styleRepository.page(any())).thenReturn(pageOf(old));

        assertDoesNotThrow(() -> styleDomain.updateByCode(updateReq(StoreStyleEnum.PageType.MINE_PAGE)));
        verify(styleRepository).update(any());
    }

    @Test
    @DisplayName("改成个人中心页: 与其他个人中心页冲突报错")
    void shouldRejectUpdateWhenOtherMinePageExists() {
        StyleDTO old = homeStyle();
        old.setTemplateCode(TEMPLATE_CODE);
        when(styleRepository.detail(STYLE_CODE)).thenReturn(old);
        when(styleRepository.page(any())).thenReturn(pageOf(mineStyle(EXISTING_MINE_CODE)));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> styleDomain.updateByCode(updateReq(StoreStyleEnum.PageType.MINE_PAGE)));
        assertTrue(exception.getMessage().contains("该模板已有个人中心页"));
    }

    @Test
    @DisplayName("改出个人中心页: 不受查重限制")
    void shouldAllowChangeOutMinePage() {
        StyleDTO old = mineStyle(STYLE_CODE);
        old.setTemplateCode(TEMPLATE_CODE);
        when(styleRepository.detail(STYLE_CODE)).thenReturn(old);

        assertDoesNotThrow(() -> styleDomain.updateByCode(updateReq(StoreStyleEnum.PageType.HOME_PAGE)));
        verify(styleRepository, never()).page(any());
        verify(styleRepository).update(any());
    }

    @Test
    @DisplayName("回归锁定: 个人中心页不能设为首页")
    void shouldRejectSetHomeStyleWithMinePage() {
        StyleDTO style = mineStyle(STYLE_CODE);
        when(styleRepository.detail(STYLE_CODE)).thenReturn(style);

        BusinessException exception = assertThrows(BusinessException.class, () -> styleDomain.setHomeStyle(STYLE_CODE));
        assertTrue(exception.getMessage().contains("仅首页样式可设为默认"));
        verify(templateRepository, never()).save(any());
    }

    /**
     * 构建存在模板的桩
     */
    private void stubTemplate() {
        StoreStyleTemplateDTO template = new StoreStyleTemplateDTO();
        template.setCode(TEMPLATE_CODE);
        template.setStyleCodeList(new ArrayList<>());
        when(templateRepository.detail(TEMPLATE_CODE)).thenReturn(template);
    }

    /**
     * 构建更新入参
     *
     * @param pageType 目标页面类型
     * @return 更新入参
     */
    private static StyleUpdateReq updateReq(StoreStyleEnum.PageType pageType) {
        StyleUpdateReq req = new StyleUpdateReq();
        req.setCode(STYLE_CODE);
        req.setName("个人中心");
        req.setPageType(pageType);
        return req;
    }

    /**
     * 构建个人中心类型样式
     *
     * @param code 样式编码
     * @return 样式
     */
    private static StyleDTO mineStyle(String code) {
        StyleDTO style = new StyleDTO();
        style.setCode(code);
        style.setPageType(StoreStyleEnum.PageType.MINE_PAGE);
        return style;
    }

    /**
     * 构建首页类型样式
     *
     * @return 样式
     */
    private static StyleDTO homeStyle() {
        StyleDTO style = new StyleDTO();
        style.setCode(STYLE_CODE);
        style.setPageType(StoreStyleEnum.PageType.HOME_PAGE);
        return style;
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
