package com.newzkl.platform.plugin.blockchain.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.blockchain.infrastructure.dao.BlockEvidenceDAO;
import com.newzkl.platform.plugin.blockchain.infrastructure.entity.BlockEvidenceDO;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.State;
import com.newzkl.platform.plugin.blockchain.model.query.EvidenceQuery;
import com.newzkl.platform.plugin.blockchain.model.update.EvidenceUpdate;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code EvidenceRepositoryImpl} 行为测试
 *
 * <p>纯 JUnit 5 + Mockito, mock DAO 验证单一持久化动作与 DO&lt;-&gt;DTO 转换, 不连数据库;
 * wrapper 更新断言 SQL set 段</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("存证仓储: DO↔DTO 转换 + 单一持久化动作")
class EvidenceRepositoryImplTest {

    @Mock
    private BlockEvidenceDAO blockEvidenceDAO;

    @InjectMocks
    private EvidenceRepositoryImpl evidenceRepository;

    @BeforeEach
    void initTableInfo() {
        // 非 Spring 环境下 lambda 缓存未初始化, 手动注册 DO 元数据供 getSqlSet 解析列名
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                BlockEvidenceDO.class);
        // getLw 为接口 default 方法, mock 默认拦截返回 null, 放行真实实现以构建查询条件
        lenient().when(blockEvidenceDAO.getLw(any())).thenCallRealMethod();
    }

    /**
     * 构造一条 DO
     */
    private BlockEvidenceDO sampleDO() {
        BlockEvidenceDO entity = new BlockEvidenceDO();
        entity.setId(100L);
        entity.setBizType(BizType.GOODS_AUDIT);
        entity.setBizNo("9527");
        entity.setEvidenceState(State.WAIT);
        entity.setRetryCount(0);
        entity.setSummary("商品审核通过摘要");
        return entity;
    }

    @Test
    @DisplayName("create: DTO 转 DO 插入, 返回回填的 id")
    void create_transfersAndInserts_returnsId() {
        BlockEvidenceDTO record = new BlockEvidenceDTO();
        record.setBizType(BizType.GOODS_AUDIT);
        record.setBizNo("9527");
        record.setSummary("商品审核通过摘要");
        doAnswer(invocation -> {
            BlockEvidenceDO entity = invocation.getArgument(0);
            entity.setId(88L);
            return 1;
        }).when(blockEvidenceDAO).insert(any(BlockEvidenceDO.class));

        Long id = evidenceRepository.create(record);

        assertEquals(88L, id);
        ArgumentCaptor<BlockEvidenceDO> captor = ArgumentCaptor.forClass(BlockEvidenceDO.class);
        verify(blockEvidenceDAO).insert(captor.capture());
        assertEquals(BizType.GOODS_AUDIT, captor.getValue().getBizType());
        assertEquals("9527", captor.getValue().getBizNo());
        assertEquals("商品审核通过摘要", captor.getValue().getSummary());
    }

    @Test
    @DisplayName("listByBizNos: 三元组+状态圈定一次 IN 查询转 DTO, 只取已上链/已核验")
    void listByBizNos_byUniqueKey_singleQuery() {
        when(blockEvidenceDAO.selectList(any())).thenReturn(List.of(sampleDO()));

        List<BlockEvidenceDTO> records = evidenceRepository.listByBizNos(BizType.GOODS_AUDIT, List.of("9527"), 1);

        assertEquals(1, records.size());
        assertEquals("9527", records.get(0).getBizNo());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<BaseLambdaQueryWrapper<BlockEvidenceDO>> captor =
                ArgumentCaptor.forClass((Class<BaseLambdaQueryWrapper<BlockEvidenceDO>>) (Class<?>) BaseLambdaQueryWrapper.class);
        verify(blockEvidenceDAO).selectList(captor.capture());
        // MP 参数惰性渲染: 先触发 SQL 片段生成, 参数才落 paramNameValuePairs
        captor.getValue().getSqlSegment();
        assertTrue(captor.getValue().getParamNameValuePairs().containsValue(BizType.GOODS_AUDIT));
        assertTrue(captor.getValue().getParamNameValuePairs().containsValue("9527"));
        assertTrue(captor.getValue().getParamNameValuePairs().containsValue(1));
        assertTrue(captor.getValue().getParamNameValuePairs().containsValue(State.SUCCESS));
        assertTrue(captor.getValue().getParamNameValuePairs().containsValue(State.VERIFIED));
    }

    @Test
    @DisplayName("listByBizNos: 空编号集合零 IO, 返回空集合")
    void listByBizNos_emptyBizNos_noIo() {
        assertTrue(evidenceRepository.listByBizNos(BizType.GOODS_AUDIT, List.of(), 1).isEmpty());

        verify(blockEvidenceDAO, never()).selectList(any());
    }

    @Test
    @DisplayName("find: 幂等键命中转 DTO, 字段镜像")
    void find_byBizKey_hit_transfersToDTO() {
        // getOne 底层走 selectList 取 first
        when(blockEvidenceDAO.selectList(any())).thenReturn(List.of(sampleDO()));

        BlockEvidenceDTO record = evidenceRepository.find(
                null, BizType.GOODS_AUDIT, "9527", null);

        assertNotNull(record);
        assertEquals(100L, record.getId());
        assertEquals(State.WAIT, record.getEvidenceState());
        assertEquals("商品审核通过摘要", record.getSummary());
    }

    @Test
    @DisplayName("find: 幂等键未命中返回 null")
    void find_byBizKey_miss_returnsNull() {
        when(blockEvidenceDAO.selectList(any())).thenReturn(List.of());

        assertNull(evidenceRepository.find(null, BizType.GOODS_AUDIT, "9527", null));
    }

    @Test
    @DisplayName("find: 按 id 命中转 DTO")
    void find_byId_hit_transfersToDTO() {
        when(blockEvidenceDAO.selectList(any())).thenReturn(List.of(sampleDO()));

        BlockEvidenceDTO record = evidenceRepository.find(100L, null, null, null);

        assertNotNull(record);
        assertEquals(100L, record.getId());
    }

    @Test
    @DisplayName("find: 条件全空拒绝")
    void find_allNull_throws() {
        assertThrows(IllegalArgumentException.class,
                () -> evidenceRepository.find(null, null, null, null));
    }

    @Test
    @DisplayName("update: 成功回填置 SUCCESS, 回填存证时间并清零 retry_count/失败原因")
    void update_successBackfill_fillsFieldsAndMarksSuccess() {
        when(blockEvidenceDAO.update(any(Wrapper.class))).thenReturn(1);

        boolean updated = evidenceRepository.update(EvidenceUpdate.success(100L, "hash-abc", "tx-abc", 2135353L));

        assertTrue(updated);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<LambdaUpdateWrapper<BlockEvidenceDO>> captor =
                ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(blockEvidenceDAO).update(captor.capture());
        String sqlSet = captor.getValue().getSqlSet();
        assertTrue(sqlSet.contains("content_hash"));
        assertTrue(sqlSet.contains("chain_tx_hash"));
        assertTrue(sqlSet.contains("block_height"));
        assertTrue(sqlSet.contains("evidence_state"));
        assertTrue(sqlSet.contains("retry_count"));
        assertTrue(sqlSet.contains("fail_reason"));
        assertTrue(sqlSet.contains("evidence_time"));
    }

    @Test
    @DisplayName("update: failReason + 状态 + retryCount 自增")
    void update_setsReasonStateAndIncrementsRetry() {
        when(blockEvidenceDAO.update(any(Wrapper.class))).thenReturn(1);

        boolean updated = evidenceRepository.update(new EvidenceUpdate()
                .setId(100L).setTarget(State.WAIT).setFailReason("boom").setCountRetry(true));

        assertTrue(updated);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<LambdaUpdateWrapper<BlockEvidenceDO>> captor =
                ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(blockEvidenceDAO).update(captor.capture());
        String sqlSet = captor.getValue().getSqlSet();
        assertTrue(sqlSet.contains("fail_reason"));
        assertTrue(sqlSet.contains("evidence_state"));
        assertTrue(sqlSet.contains("retry_count"));
    }

    @Test
    @DisplayName("update: id 为空短路返回 false, 不触发更新")
    void update_nullId_shortCircuits() {
        assertFalse(evidenceRepository.update(new EvidenceUpdate().setTarget(State.CHAINING)));

        verify(blockEvidenceDAO, never()).update(any(Wrapper.class));
    }

    @Test
    @DisplayName("pageByQuery: 分页查 DO 转 DTO 分页, 总数与记录一并转换")
    void pageByQuery_transfersPage() {
        Page<BlockEvidenceDO> source = new Page<>(1, 10, 1);
        source.setRecords(List.of(sampleDO()));
        when(blockEvidenceDAO.selectPage(any(Page.class), any(Wrapper.class))).thenReturn(source);

        EvidenceQuery query = new EvidenceQuery();
        query.setExcludeState(State.WAIT);
        IPage<BlockEvidenceDTO> page = evidenceRepository.pageByQuery(query);

        assertEquals(1, page.getTotal());
        assertEquals(1, page.getRecords().size());
        assertEquals(100L, page.getRecords().get(0).getId());
        assertEquals(State.WAIT, page.getRecords().get(0).getEvidenceState());
    }

    @Test
    @DisplayName("getLw: 数据权限圈定拼 account_id IN + account_type, 状态等值/排除拼 evidence_state")
    void getLw_appliesScopeAndStateConditions() {
        EvidenceQuery query = new EvidenceQuery();
        query.setAccountIdList(List.of(66L));
        query.setAccountType(1);
        query.setEvidenceState(State.CHAINING);
        query.setExcludeState(State.WAIT);

        BaseLambdaQueryWrapper<BlockEvidenceDO> lw = blockEvidenceDAO.getLw(query);

        String sql = lw.getSqlSegment();
        assertTrue(sql.contains("account_id"));
        assertTrue(sql.contains("account_type"));
        assertTrue(sql.contains("evidence_state"));
        assertTrue(lw.getParamNameValuePairs().containsValue(66L));
        assertTrue(lw.getParamNameValuePairs().containsValue(1));
        assertTrue(lw.getParamNameValuePairs().containsValue(State.CHAINING));
        assertTrue(lw.getParamNameValuePairs().containsValue(State.WAIT));
    }

    @Test
    @DisplayName("getLw: 圈定参数全空不拼账户/状态条件, 仅主键空判")
    void getLw_emptyScope_noConditions() {
        BaseLambdaQueryWrapper<BlockEvidenceDO> lw = blockEvidenceDAO.getLw(new EvidenceQuery());

        String sql = lw.getSqlSegment() == null ? "" : lw.getSqlSegment();
        assertFalse(sql.contains("account_id"));
        assertFalse(sql.contains("account_type"));
        assertFalse(sql.contains("evidence_state"));
    }

    @Test
    @DisplayName("listAllByGroupNo: 聚合编号+账户口径一次查询, 不过滤状态")
    void listAllByGroupNo_noStateFilter_singleQuery() {
        when(blockEvidenceDAO.selectList(any())).thenReturn(List.of(sampleDO()));

        List<BlockEvidenceDTO> records = evidenceRepository.listAllByGroupNo("DD2026001", 1);

        assertEquals(1, records.size());
        assertEquals("9527", records.get(0).getBizNo());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<BaseLambdaQueryWrapper<BlockEvidenceDO>> captor =
                ArgumentCaptor.forClass((Class<BaseLambdaQueryWrapper<BlockEvidenceDO>>) (Class<?>) BaseLambdaQueryWrapper.class);
        verify(blockEvidenceDAO).selectList(captor.capture());
        // MP 参数惰性渲染: 先触发 SQL 片段生成, 参数才落 paramNameValuePairs
        String sql = captor.getValue().getSqlSegment();
        assertTrue(captor.getValue().getParamNameValuePairs().containsValue("DD2026001"));
        assertTrue(captor.getValue().getParamNameValuePairs().containsValue(1));
        // 全状态口径: 不拼 evidence_state 条件
        assertFalse(sql.contains("evidence_state"));
    }

    @Test
    @DisplayName("listAllByGroupNo: 聚合编号空白零 IO, 返回空集合")
    void listAllByGroupNo_blank_noIo() {
        assertTrue(evidenceRepository.listAllByGroupNo(" ", 1).isEmpty());

        verify(blockEvidenceDAO, never()).selectList(any());
    }
}
