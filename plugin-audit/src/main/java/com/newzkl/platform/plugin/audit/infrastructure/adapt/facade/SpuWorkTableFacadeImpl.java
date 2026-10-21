package com.newzkl.platform.plugin.audit.infrastructure.adapt.facade;

import com.newzkl.platform.plugin.audit.domain.adapt.repository.SpuWorkTableRepository;
import com.newzkl.platform.plugin.audit.facade.SpuWorkTableFacade;
import com.newzkl.platform.plugin.audit.facade.model.SpuWorkTableRpcQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * SPU 变更工单查询 facade 实现
 */
@Component
@RequiredArgsConstructor
public class SpuWorkTableFacadeImpl implements SpuWorkTableFacade {

    private final SpuWorkTableRepository spuWorkTableRepository;

    @Override
    public long countAuditing(SpuWorkTableRpcQuery query) {
        return spuWorkTableRepository.countAuditing(query == null ? null : query.getAccountId());
    }
}
