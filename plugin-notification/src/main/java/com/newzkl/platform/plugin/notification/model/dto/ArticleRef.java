package com.newzkl.platform.plugin.notification.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 通知引用的文章
 *
 * @author KC
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ArticleRef {

    /**
     * 文章ID
     */
    private Long id;

    /**
     * 文章标题
     */
    private String title;

    /**
     * 文章内容
     * @ext 富文本HTML
     */
    private String content;

    /**
     * 封面图URL
     */
    private String coverImage;

    /**
     * 是否显示
     */
    private Boolean visible;
}
