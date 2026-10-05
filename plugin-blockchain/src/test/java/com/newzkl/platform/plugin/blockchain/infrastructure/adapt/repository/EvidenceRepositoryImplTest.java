package com.newzkl.platform.plugin.blockchain.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.newzkl.platform.plugin.blockchain.infrastructure.dao.BlockEvidenceDAO;
import com.newzkl.platform.plugin.blockchain.infrastructure.entity.BlockEvidenceDO;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceBizType;
import com.newzkl.platform.plugin.blockchain.model.enums.EvidenceStateEnum;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code EvidenceRepositoryImpl} 行为测试
 *
 * <p>纯 JUnit 5 + Mockito, mock DAO 验证单持久化动作与 DO&lt;-&gt;DTO 转换, 不连数据库</p>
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
    }

    /**
     * 构造一条 DO
     */
    private BlockEvidenceDO sampleDO() {
        BlockEvidenceDO entity = new BlockEvidenceDO();
        entity.setId(100L);
        entity.setBizType(EvidenceBizType.GOODS_AUDIT.getCode());
        entity.setBizNo("9527");
        entity.setEvidenceState("WAIT");
        entity.setRetryCount(0);
        entity.setContent("{\"spuId\":9527}");
        return entity;
    }

    @Test
    @DisplayName("create: DTO 转 DO 插入, 返回回填的 id")
    void create_transfersAndInserts_returnsId() {
        BlockEvidenceDTO record = new BlockEvidenceDTO();
        record.setBizType(EvidenceBizType.GOODS_AUDIT.getCode());
        record.setBizNo("9527");
        record.setContent("{\"spuId\":9527}");
        doAnswer(invocation -> {
            BlockEvidenceDO entity = invocation.getArgument(0);
            entity.setId(88L);
            return 1;
        }).when(blockEvidenceDAO).insert(any(BlockEvidenceDO.class));

        Long id = evidenceRepository.create(record);

        assertEquals(88L, id);
        ArgumentCaptor<BlockEvidenceDO> captor = ArgumentCaptor.forClass(BlockEvidenceDO.class);
        verify(blockEvidenceDAO).insert(captor.capture());
        assertEquals(EvidenceBizType.GOODS_AUDIT.getCode(), captor.getValue().getBizType());
        assertEquals("9527", captor.getValue().getBizNo());
        assertEquals("{\"spuId\":9527}", captor.getValue().getContent());
    }

    @Test
    @DisplayName("findByBizTypeAndBizNo: 命中转 DTO, 字段镜像")
    void findByBizTypeAndBizNo_hit_transfersToDTO() {
        when(blockEvidenceDAO.selectOne(any())).thenReturn(sampleDO());

        BlockEvidenceDTO record = evidenceRepository.findByBizTypeAndBizNo(
                EvidenceBizType.GOODS_AUDIT.getCode(), "9527");

        assertNotNull(record);
        assertEquals(100L, record.getId());
        assertEquals("WAIT", record.getEvidenceState());
        assertEquals("{\"spuId\":9527}", record.getContent());
    }

    @Test
    @DisplayName("findByBizTypeAndBizNo: 未命中返回 null")
    void findByBizTypeAndBizNo_miss_returnsNull() {
        when(blockEvidenceDAO.selectOne(any())).thenReturn(null);

        assertNull(evidenceRepository.findByBizTypeAndBizNo(EvidenceBizType.GOODS_AUDIT.getCode(), "9527"));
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
    @DisplayName("listByState: DO 列表转 DTO 列表")
    void listByState_transfersList() {
        when(blockEvidenceDAO.selectList(any())).thenReturn(List.of(sampleDO()));

        List<BlockEvidenceDTO> list = evidenceRepository.listByState(EvidenceStateEnum.WAIT.getCode(), 100);

        assertEquals(1, list.size());
        assertEquals(100L, list.get(0).getId());
        assertEquals("WAIT", list.get(0).getEvidenceState());
    }

    @Test
    @DisplayName("updateResult: 回填 hash 并置 SUCCESS + evidenceTime, retry_count 清零重计后置重试")
    void updateResult_fillsFieldsAndMarksSuccess() {
        when(blockEvidenceDAO.updateById(any(BlockEvidenceDO.class))).thenReturn(1);
        LocalDateTime before = LocalDateTime.now();

        boolean updated = evidenceRepository.updateResult(100L, "hash-abc", null);

        assertTrue(updated);
        ArgumentCaptor<BlockEvidenceDO> captor = ArgumentCaptor.forClass(BlockEvidenceDO.class);
        verify(blockEvidenceDAO).updateById(captor.capture());
        BlockEvidenceDO entity = captor.getValue();
        assertEquals(100L, entity.getId());
        assertEquals("hash-abc", entity.getContentHash());
        assertEquals(EvidenceStateEnum.SUCCESS.getCode(), entity.getEvidenceState());
        assertEquals(0, entity.getRetryCount());
        assertNotNull(entity.getEvidenceTime());
        assertTrue(!entity.getEvidenceTime().isBefore(before));
    }

    @Test
    @DisplayName("updateRetry: failReason + 状态 + retryCount 自增")
    void updateRetry_setsReasonStateAndIncrementsRetry() {
        when(blockEvidenceDAO.update(any(Wrapper.class))).thenReturn(1);

        boolean updated = evidenceRepository.updateRetry(100L, "boom", "WAIT");

        assertTrue(updated);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<LambdaUpdateWrapper<BlockEvidenceDO>> captor =
                ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(blockEvidenceDAO).update(captor.capture());
        LambdaUpdateWrapper<BlockEvidenceDO> wrapper = captor.getValue();
        String sqlSet = wrapper.getSqlSet();
        assertTrue(sqlSet.contains("fail_reason"));
        assertTrue(sqlSet.contains("evidence_state"));
        assertTrue(sqlSet.contains("retry_count"));
    }
}
