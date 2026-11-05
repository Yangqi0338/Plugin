package com.newzkl.platform.plugin.notification.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.content.facade.ArticleFacade;
import com.newzkl.platform.base.biz.content.facade.model.ArticleRpcQuery;
import com.newzkl.platform.base.biz.content.facade.model.ArticleRpcVO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.plugin.notification.domain.adapt.api.ArticleApi;
import com.newzkl.platform.plugin.notification.model.dto.ArticleRef;
import org.springframework.stereotype.Component;

/**
 * {@link ArticleApi} 出站实现, 经内容域 {@link ArticleFacade} 读取文章
 *
 * @author KC
 */
@Component
public class ArticleApiImpl implements ArticleApi {

    @RpcReference
    private ArticleFacade articleFacade;

    @Override
    public ArticleRef getArticle(Long articleId) {
        ArticleRpcVO article = articleFacade.getArticle(ArticleRpcQuery.of(articleId));
        return article == null ? null : TransferUtils.transfer(article, ArticleRef.class);
    }
}
