package com.newzkl.platform.plugin.scm.service;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.goods.domain.brand.repository.BrandRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuCategoryRepository;
import com.newzkl.platform.base.biz.goods.model.goods.entity.BrandDTO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.brand.SpuCategoryVO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum.YesOrNo;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.facade.ApiCategoryVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import com.newzkl.platform.plugin.openapi.action.cmd.GoodsCmd;
import com.newzkl.platform.plugin.scm.gateway.PlatformGateway;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** 维护渠道可见的本地分类树及商品实际使用的品牌。 */
@Service
@RequiredArgsConstructor
public class PlatformCatalogService {
    private static final Long SYNC_CREATOR_ID = 0L;

    private final PlatformGateway gateway;
    private final SpuCategoryRepository categories;
    private final BrandRepository brands;

    /** 初审和选品均以渠道回查的商品为准，和本地建品共用事务。 */
    @Transactional(rollbackFor = Exception.class)
    public void bind(ApiSpuVO source, SpuDTO local) {
        Long categoryId = source.getCategoryId();
        Long brandId = source.getBrandId();
        require((categoryId == null || categoryId >= 0) && (brandId == null || brandId >= 0));
        var category = categoryId == null || categoryId == 0 ? null : categories.category(categoryId);
        var brand = brandId == null || brandId == 0 ? null : brands.brandById(brandId);
        require(category == null || SYNC_CREATOR_ID.equals(category.getCreatorId()));
        require(brand == null || SYNC_CREATOR_ID.equals(brand.getCreatorId()));
        boolean missingCategory = categoryId != null && categoryId > 0 && category == null;
        boolean missingBrand = brandId != null && brandId > 0 && brand == null;
        if (missingCategory || missingBrand) {
            Set<Long> visible = refreshCategories();
            require(categoryId == null || categoryId == 0 || visible.contains(categoryId));
            if (missingBrand) {
                refreshBrands(List.of(brandId), visible, true);
            }
        }
        local.setCategoryId(categoryId);
        local.setBrandId(brandId);
    }

    /** 先验证完整父链，再按固定主键顺序落库。空响应可能是网关错误，不能据此清空本地。 */
    @Transactional(rollbackFor = Exception.class)
    public Set<Long> refreshCategories() {
        var request = new GoodsCmd.CategoryListReq();
        request.setPid(0L);
        List<ApiCategoryVO> snapshot = gateway.getCategoryList(request);
        require(snapshot != null && !snapshot.isEmpty());
        Map<Long, ApiCategoryVO> nodes = new TreeMap<>();
        for (var node : snapshot) {
            require(node != null && node.getId() != null && node.getId() > 0 && StrUtil.isNotBlank(node.getName()));
            require(nodes.put(node.getId(), node) == null);
        }
        var existing = categories.listByIdsOrCreatorId(nodes.keySet(), SYNC_CREATOR_ID)
                .stream().collect(Collectors.toMap(SpuCategoryVO::getId, row -> row));
        var inserts = new HashSet<Long>();
        Map<Long, SpuCategoryVO> rows = new TreeMap<>();
        for (var node : nodes.values()) {
            var old = existing.remove(node.getId());
            require(old == null || SYNC_CREATOR_ID.equals(old.getCreatorId()));
            if (old == null) {
                inserts.add(node.getId());
            }
            var row = category(node, nodes);
            if (old == null || !sameCategory(old, row)) {
                rows.put(node.getId(), row);
            }
        }
        for (var row : rows.values()) {
            if (inserts.contains(row.getId())) {
                require(categories.insert(row));
            } else {
                require(categories.updateById(row));
            }
        }
        for (var missing : existing.values()) {
            if (SYNC_CREATOR_ID.equals(missing.getCreatorId()) && missing.getIsEnabled() != YesOrNo.NO) {
                var disabled = new SpuCategoryVO();
                disabled.setId(missing.getId());
                disabled.setIsEnabled(YesOrNo.NO);
                require(categories.updateById(disabled));
            }
        }
        return nodes.keySet();
    }

    private SpuCategoryVO category(ApiCategoryVO node, Map<Long, ApiCategoryVO> nodes) {
        var row = new SpuCategoryVO();
        row.setId(node.getId());
        row.setCreatorId(SYNC_CREATOR_ID);
        row.setAccountId(0L);
        row.setName(node.getName());
        row.setImg(node.getImg());
        row.setDesc(node.getDesc());
        row.setIdx(Objects.requireNonNullElse(node.getIdx(), 0));
        row.setIsEnabled(Objects.requireNonNullElse(node.getIsEnabled(), YesOrNo.YES));
        row.setPid(Objects.requireNonNullElse(node.getPid(), 0L));
        var seen = new HashSet<Long>();
        var path = new StringBuilder();
        Long parent = row.getPid();
        while (parent != 0L) {
            require(seen.add(parent) && nodes.containsKey(parent));
            path.insert(0, parent + ",");
            parent = Objects.requireNonNullElse(nodes.get(parent).getPid(), 0L);
        }
        row.setPidList("0," + path);
        row.setLevel(seen.size() + 1);
        return row;
    }

    private boolean sameCategory(SpuCategoryVO old, SpuCategoryVO row) {
        return Objects.equals(old.getPidList(), row.getPidList()) && Objects.equals(old.getLevel(), row.getLevel())
                && Objects.equals(old.getPid(), row.getPid()) && Objects.equals(old.getName(), row.getName())
                && Objects.equals(old.getImg(), row.getImg()) && Objects.equals(old.getDesc(), row.getDesc())
                && Objects.equals(old.getIdx(), row.getIdx()) && old.getIsEnabled() == row.getIsEnabled();
    }

    /** 仅校对已导入的品牌，删除或暂时不可查的品牌保留历史引用。 */
    public void reconcileBrands(Set<Long> visible) {
        List<Long> ids = brands.listIdsByCreatorId(SYNC_CREATOR_ID);
        for (int start = 0; start < ids.size(); start += 100) {
            refreshBrands(ids.subList(start, Math.min(start + 100, ids.size())), visible, false);
        }
    }

    private void refreshBrands(List<Long> ids, Set<Long> visible, boolean required) {
        var request = new GoodsCmd.BrandIdsReq();
        request.setBrandIds(ids.stream().map(String::valueOf).toList());
        var snapshot = gateway.getBrands(request);
        require(snapshot != null && (!required || snapshot.size() == 1));
        for (var item : snapshot) {
            require(item != null && request.getBrandIds().contains(item.getBrandId()) && StrUtil.isNotBlank(item.getBrandName()));
            Long id = Long.valueOf(item.getBrandId());
            var old = brands.brandById(id);
            require(old == null || SYNC_CREATOR_ID.equals(old.getCreatorId()));
            var row = new BrandDTO();
            row.setId(id);
            row.setAccountId(0L);
            row.setCreatorId(SYNC_CREATOR_ID);
            row.setName(item.getBrandName());
            row.setLogo(item.getLogo());
            row.setCategoryIdList(item.getCategoryIdList() == null ? List.of() : item.getCategoryIdList().stream()
                    .filter(visible::contains).distinct().toList());
            if (old == null) {
                require(brands.insert(row));
            } else if (!Objects.equals(old.getName(), row.getName()) || !Objects.equals(old.getLogo(), row.getLogo())
                    || !Objects.equals(old.getCategoryIdList(), row.getCategoryIdList())) {
                require(brands.updateById(row));
            }
        }
    }

    private static void require(boolean valid) {
        ThrowsException.isFalse(valid, SpuErrorCode.THIRD_PARTY_DATA_UNAVAILABLE);
    }
}
