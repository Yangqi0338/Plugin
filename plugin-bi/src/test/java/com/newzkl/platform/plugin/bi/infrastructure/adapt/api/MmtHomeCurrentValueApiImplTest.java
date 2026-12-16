package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreAccountRepository;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreRepository;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.plugin.bi.model.dto.MmtHomeScope;
import com.newzkl.platform.plugin.bi.model.dto.MmtStoreBrief;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("MMT 当前值端口")
class MmtHomeCurrentValueApiImplTest {

    @Mock
    private StoreRepository storeRepository;
    @Mock
    private StoreGoodsRepository storeGoodsRepository;
    @Mock
    private StoreAccountRepository storeAccountRepository;
    @Mock
    private SpuRepository spuRepository;

    private MmtHomeCurrentValueApiImpl api;

    @BeforeEach
    void setUp() {
        api = new MmtHomeCurrentValueApiImpl(storeRepository, storeGoodsRepository, storeAccountRepository,
                spuRepository);
    }

    @Test
    @DisplayName("当前有效店铺数取范围门店数，空范围为 0")
    void storeCountReflectsCurrentScope() {
        MmtHomeScope scope = new MmtHomeScope();
        scope.setStoreIds(Set.of(1L, 2L));

        assertEquals(2, api.storeCount(scope));
        assertEquals(0, api.storeCount(new MmtHomeScope()));
        assertEquals(0, api.storeCount(null));
    }

    @Test
    @DisplayName("门店编号取门店主键且仅当前账号门店为自营")
    void storeBriefsBuildCodeAndSelfOperatedFlag() {
        StoreDTO own = store(1L, 100L, "自营门店");
        StoreDTO other = store(2L, 200L, "其它门店");
        when(storeRepository.storeList(any())).thenReturn(List.of(own, other));

        Map<Long, MmtStoreBrief> briefs = api.storeBriefs(List.of(1L, 2L), 100L);

        assertEquals(2, briefs.size());
        assertEquals("1", briefs.get(1L).getStoreCode());
        assertTrue(briefs.get(1L).getSelfOperated());
        assertEquals("2", briefs.get(2L).getStoreCode());
        assertFalse(briefs.get(2L).getSelfOperated());
    }

    @Test
    @DisplayName("空门店集合不查询仓库")
    void emptyStoreIdsReturnEmptyBriefs() {
        assertTrue(api.storeBriefs(List.of(), 100L).isEmpty());
        verifyNoInteractions(storeRepository);
    }

    private StoreDTO store(Long id, Long channelId, String name) {
        StoreDTO store = new StoreDTO();
        store.setId(id);
        store.setChannelId(channelId);
        store.setName(name);
        store.setLogo("logo-" + id);
        return store;
    }
}
