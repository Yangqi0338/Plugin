package com.newzkl.platform.plugin.platform.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.tenant.domain.adapt.api.TenantSupplierApi;
import com.newzkl.platform.base.biz.tenant.domain.context.TenantContext;
import com.newzkl.platform.base.biz.tenant.model.req.TenantSupplierQuery;
import com.newzkl.platform.base.biz.tenant.model.vo.TenantSupplierVO;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.plugin.platform.infrastructure.dao.PlatformSupplierDAO;
import com.newzkl.platform.plugin.platform.infrastructure.entity.PlatformSupplierDO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 自营平台租户供应商出站端口实现
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class TenantSupplierApiImpl implements TenantSupplierApi {

    private final PlatformSupplierDAO platformSupplierDAO;

    @Override
    public Page<TenantSupplierVO> page(Long tenantId, TenantSupplierQuery query) {
        Page<PlatformSupplierDO> doPage = RepositorySupport.page(query);
        LambdaQueryWrapper<PlatformSupplierDO> wrapper = new LambdaQueryWrapper<PlatformSupplierDO>()
                .eq(PlatformSupplierDO::getTenantId, tenantId)
                .like(StrUtil.isNotBlank(query.getName()), PlatformSupplierDO::getName, query.getName())
                .orderByDesc(PlatformSupplierDO::getCreateTime);
        TenantContext.runIgnore(() -> platformSupplierDAO.selectPage(doPage, wrapper));

        Page<TenantSupplierVO> voPage = new Page<>(doPage.getCurrent(), doPage.getSize(), doPage.getTotal());
        voPage.setRecords(doPage.getRecords().stream().map(this::toVO).toList());
        return voPage;
    }

    @Override
    public Map<Long, Long> countByTenantIds(List<Long> tenantIds) {
        if (CollUtil.isEmpty(tenantIds)) {
            return Map.of();
        }
        QueryWrapper<PlatformSupplierDO> wrapper = new QueryWrapper<PlatformSupplierDO>()
                .select("tenant_id", "COUNT(*) AS supplier_count")
                .in("tenant_id", tenantIds)
                .groupBy("tenant_id");
        List<Map<String, Object>> rows = TenantContext.callIgnore(() -> platformSupplierDAO.selectMaps(wrapper));
        Map<Long, Long> result = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Long tenantId = MapUtil.getLong(row, "tenant_id");
            if (tenantId != null) {
                result.put(tenantId, MapUtil.getLong(row, "supplier_count", 0L));
            }
        }
        return result;
    }

    private TenantSupplierVO toVO(PlatformSupplierDO supplier) {
        TenantSupplierVO vo = TransferUtils.transfer(supplier, TenantSupplierVO.class);
        if (supplier.getCompanyInfo() != null) {
            vo.setCompanyName(supplier.getCompanyInfo().getCompanyName());
        }
        vo.setInTime(supplier.getInTime());
        return vo;
    }
}
