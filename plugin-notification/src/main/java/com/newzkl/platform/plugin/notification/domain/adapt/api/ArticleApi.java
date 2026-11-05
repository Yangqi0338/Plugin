package com.newzkl.platform.plugin.notification.domain.adapt.api;

import com.newzkl.platform.plugin.notification.model.dto.ArticleRef;

/**
 * 文章出站端口
 *
 * @author KC
 */
public interface ArticleApi {

    /**
     * 按ID读取文章
     *
     * @param articleId 文章ID
     * @return 文章, 不存在时返回 null
     */
    ArticleRef getArticle(Long articleId);
}
