package com.newzkl.platform.plugin.wxapp.action.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.base.biz.course.domain.service.CourseDomain;
import com.newzkl.platform.base.biz.course.model.course.query.CourseQuery;
import com.newzkl.platform.base.biz.course.model.course.res.AppCourseRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序课程接口
 */
@RestController
@RequestMapping("/wxapi/platform/appCourse")
@RequiredArgsConstructor
public class WxappCourseController {

    private final CourseDomain courseDomain;

    /**
     * 课程分页
     *
     * @param query 查询条件
     * @return 分页结果
     */
    @PostMapping("/page")
    public PlatformResult<IPage<AppCourseRes>> page(@RequestBody CourseQuery query) {
        return PlatformResult.success(courseDomain.appPageQuery(query));
    }
}
