package com.newzkl.platform.plugin.ruleTemplate.infrastructure.repository;

import com.newzkl.platform.plugin.ruleTemplate.infrastructure.dao.StyleDAO;
import com.newzkl.platform.plugin.ruleTemplate.infrastructure.dao.StoreStyleTemplateDAO;
import com.newzkl.platform.plugin.ruleTemplate.infrastructure.entity.StyleDO;
import com.newzkl.platform.plugin.ruleTemplate.infrastructure.entity.StoreStyleTemplateDO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StyleDTO;
import com.newzkl.platform.plugin.ruleTemplate.model.entity.StoreStyleTemplateDTO;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** 锁定生成标识回传与无定位更新防护。 */
class StylePersistenceTest {
    @Test
    void insertReturnsGeneratedStyleIdAndCodeWithTemplateBinding() {
        StyleDAO dao = mock(StyleDAO.class);
        when(dao.insert(any(StyleDO.class))).thenAnswer(invocation -> {
            StyleDO persisted = invocation.getArgument(0);
            assertNull(persisted.getCreatorId());
            persisted.setId(31L);
            persisted.setCreatorId(7L);
            persisted.setStyleCode("generated-home");
            return 1;
        });
        StyleDTO input = new StyleDTO();
        input.setTemplateId(21L);
        StyleDTO result = new StyleRepositoryImpl(dao).create(input);

        assertEquals(31L, result.getId());
        assertEquals(7L, result.getCreatorId());
        assertEquals("generated-home", result.getStyleCode());
        assertEquals(21L, result.getTemplateId());
        assertNull(input.getId());
        assertNull(input.getStyleCode());
    }

    @Test
    void templateSaveReturnsGeneratedIdWithoutLosingStyleCodeList() {
        StoreStyleTemplateDAO dao = mock(StoreStyleTemplateDAO.class);
        when(dao.insertOrUpdate(any(StoreStyleTemplateDO.class))).thenAnswer(invocation -> {
            StoreStyleTemplateDO persisted = invocation.getArgument(0);
            assertNull(persisted.getCreatorId());
            persisted.setId(21L);
            persisted.setCreatorId(7L);
            return true;
        });
        StoreStyleTemplateDTO input = new StoreStyleTemplateDTO();
        input.setStyleCode("home");
        input.setStyleCodeList(List.of("home", "detail"));
        StoreStyleTemplateDTO result = new StoreStyleTemplateRepositoryImpl(dao).save(input);

        assertEquals(21L, result.getId());
        assertEquals(7L, result.getCreatorId());
        assertEquals("home", result.getStyleCode());
        assertEquals(List.of("home", "detail"), result.getStyleCodeList());
        assertNull(input.getId());
    }

    @Test
    void unlocatedUpdatesAreRejectedBeforeCallingMapper() {
        StyleDAO dao = mock(StyleDAO.class);
        StyleRepositoryImpl repository = new StyleRepositoryImpl(dao);
        StyleDTO blank = new StyleDTO();
        blank.setStyleCode("  ");

        assertThrows(IllegalArgumentException.class, () -> repository.update(null));
        assertThrows(IllegalArgumentException.class, () -> repository.update(new StyleDTO()));
        assertThrows(IllegalArgumentException.class, () -> repository.update(blank));
        verifyNoInteractions(dao);
    }
}
