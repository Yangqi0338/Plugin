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
import com.newzkl.platform.base.common.core.model.enums.EvidenceBizType;
import com.newzkl.platform.base.common.core.model.enums.EvidenceStateEnum;
import com.newzkl.platform.plugin.blockchain.model.query.EvidenceQuery;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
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
        entity.setBizType(EvidenceBizType.GOODS_AUDIT);
        entity.setBizNo("9527");
        entity.setEvidenceState(EvidenceStateEnum.WAIT);
        entity.setRetryCount(0);
        entity.setSummary("商品审核通过摘要");
        return entity;
    }

    @Test
    @DisplayName("create: DTO 转 DO 插入, 返回回填的 id")
    void create_transfersAndInserts_returnsId() {
        BlockEvidenceDTO record = new BlockEvidenceDTO();
        record.setBizType(EvidenceBizType.GOODS_AUDIT);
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
        assertEquals(EvidenceBizType.GOODS_AUDIT, captor.getValue().getBizType());
        assertEquals("9527", captor.getValue().getBizNo());
        assertEquals("商品审核通过摘要", captor.getValue().getSummary());
    }

    @Test
    @DisplayName("findByBizTypeAndBizNo: 命中转 DTO, 字段镜像")
    void findByBizTypeAndBizNo_hit_transfersToDTO() {
        // getOne 底层走 selectList 取 first
        when(blockEvidenceDAO.selectList(any())).thenReturn(List.of(sampleDO()));

        BlockEvidenceDTO record = evidenceRepository.findByBizTypeAndBizNo(
                EvidenceBizType.GOODS_AUDIT, "9527");

        assertNotNull(record);
        assertEquals(100L, record.getId());
        assertEquals(EvidenceStateEnum.WAIT, record.getEvidenceState());
        assertEquals("商品审核通过摘要", record.getSummary());
    }

    @Test
    @DisplayName("findByBizTypeAndBizNo: 未命中返回 null")
    void findByBizTypeAndBizNo_miss_returnsNull() {
        when(blockEvidenceDAO.selectList(any())).thenReturn(List.of());

        assertNull(evidenceRepository.findByBizTypeAndBizNo(EvidenceBizType.GOODS_AUDIT, "9527"));
    }

    @Test
    @DisplayName("findById: 命中转 DTO")
    void findById_hit_transfersToDTO() {
        when(blockEvidenceDAO.selectById(100L)).thenReturn(sampleDO());

        BlockEvidenceDTO record = evidenceRepository.findById(100L);

        assertNotNull(record);
        assertEquals(100L, record.getId());
    }

    @Test
    @DisplayName("listByState: 直构 wrapper 等值查询, DO 列表转 DTO 列表")
    void listByState_transfersList() {
        when(blockEvidenceDAO.selectList(any(Wrapper.class))).thenReturn(List.of(sampleDO()));

        List<BlockEvidenceDTO> list = evidenceRepository.listByState(EvidenceStateEnum.WAIT, 100);

        assertEquals(1, list.size());
        assertEquals(100L, list.get(0).getId());
        assertEquals(EvidenceStateEnum.WAIT, list.get(0).getEvidenceState());
    }

    @Test
    @DisplayName("updateResult: 回填 hash 置 SUCCESS, 清失败标记并清零 retry_count")
    void updateResult_fillsFieldsAndMarksSuccess() {
        when(blockEvidenceDAO.update(any(Wrapper.class))).thenReturn(1);

        boolean updated = evidenceRepository.updateResult(100L, "hash-abc", "tx-abc");

        assertTrue(updated);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<LambdaUpdateWrapper<BlockEvidenceDO>> captor =
                ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(blockEvidenceDAO).update(captor.capture());
        String sqlSet = captor.getValue().getSqlSet();
        assertTrue(sqlSet.contains("content_hash"));
        assertTrue(sqlSet.contains("chain_tx_hash"));
        assertTrue(sqlSet.contains("evidence_state"));
        assertTrue(sqlSet.contains("retry_count"));
        assertTrue(sqlSet.contains("fail_reason"));
        assertTrue(sqlSet.contains("evidence_time"));
    }

    @Test
    @DisplayName("updateRetry: failReason + 状态 + retryCount 自增")
    void updateRetry_setsReasonStateAndIncrementsRetry() {
        when(blockEvidenceDAO.update(any(Wrapper.class))).thenReturn(1);

        boolean updated = evidenceRepository.updateRetry(100L, "boom", EvidenceStateEnum.WAIT);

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
    @DisplayName("pageByQuery: 分页查 DO 转 DTO 分页, 总数与记录一并转换")
    void pageByQuery_transfersPage() {
        Page<BlockEvidenceDO> source = new Page<>(1, 10, 1);
        source.setRecords(List.of(sampleDO()));
        when(blockEvidenceDAO.selectPage(any(Page.class), any(Wrapper.class))).thenReturn(source);

        EvidenceQuery query = new EvidenceQuery();
        query.setExcludeState(EvidenceStateEnum.WAIT);
        IPage<BlockEvidenceDTO> page = evidenceRepository.pageByQuery(query);

        assertEquals(1, page.getTotal());
        assertEquals(1, page.getRecords().size());
        assertEquals(100L, page.getRecords().get(0).getId());
        assertEquals(EvidenceStateEnum.WAIT, page.getRecords().get(0).getEvidenceState());
    }

    @Test
    @DisplayName("getLw: 数据权限圈定拼 account_id IN + account_type, 排除状态拼 evidence_state !=")
    void getLw_appliesScopeAndStateConditions() {
        EvidenceQuery query = new EvidenceQuery();
        query.setAccountIdList(List.of(66L));
        query.setAccountType(1);
        query.setExcludeState(EvidenceStateEnum.WAIT);

        BaseLambdaQueryWrapper<BlockEvidenceDO> lw = blockEvidenceDAO.getLw(query);

        String sql = lw.getSqlSegment();
        assertTrue(sql.contains("account_id"));
        assertTrue(sql.contains("account_type"));
        assertTrue(sql.contains("evidence_state"));
        assertTrue(lw.getParamNameValuePairs().containsValue(66L));
        assertTrue(lw.getParamNameValuePairs().containsValue(1));
        assertTrue(lw.getParamNameValuePairs().containsValue(EvidenceStateEnum.WAIT));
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
}
