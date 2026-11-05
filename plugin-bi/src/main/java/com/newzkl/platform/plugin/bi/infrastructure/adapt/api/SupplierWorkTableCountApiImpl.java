package com.newzkl.platform.plugin.bi.infrastructure.adapt.api;

import com.newzkl.platform.plugin.audit.domain.adapt.repository.SpuWorkTableRepository;
import com.newzkl.platform.plugin.bi.domain.adapt.api.SupplierWorkTableCountApi;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 供应商待审核工单计数出站端口实现
 *
 * <p>直查 plugin-audit 工单域仓储, 统计该供应商待审核(AUDITING)工单数</p>
 */
@Component
@RequiredArgsConstructor
public class SupplierWorkTableCountApiImpl implements SupplierWorkTableCountApi {

    private final SpuWorkTableRepository spuWorkTableRepository;

    @Override
    public int countPendingWorkOrder(Long accountId) {
        return Math.toIntExact(spuWorkTableRepository.countAuditing(accountId));
    }
}
