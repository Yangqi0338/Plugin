package com.newzkl.platform.plugin.wxapp.action.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.base.biz.course.domain.service.LecturerDomain;
import com.newzkl.platform.base.biz.course.model.lecturer.query.LecturerQuery;
import com.newzkl.platform.base.biz.course.model.lecturer.res.LecturerRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序讲师接口
 */
@RestController
@RequestMapping("/wxapi/lecturer")
@RequiredArgsConstructor
public class WxappLecturerController {

    private final LecturerDomain lecturerDomain;

    /**
     * 按主键查讲师
     *
     * @param id 讲师主键
     * @return 讲师视图
     */
    @GetMapping("/get/{id}")
    public PlatformResult<LecturerRes> get(@PathVariable("id") Long id) {
        return PlatformResult.success(lecturerDomain.getById(id));
    }

    /**
     * 分页查讲师
     *
     * @param query 查询条件
     * @return 分页结果
     */
    @PostMapping("/page")
    public PlatformResult<IPage<LecturerRes>> page(@RequestBody LecturerQuery query) {
        return PlatformResult.success(lecturerDomain.pageQuery(query));
    }
}
