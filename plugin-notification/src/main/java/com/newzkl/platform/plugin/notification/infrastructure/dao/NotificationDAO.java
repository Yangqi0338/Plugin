package com.newzkl.platform.plugin.notification.infrastructure.dao;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.plugin.notification.infrastructure.entity.NotificationDO;
import com.newzkl.platform.plugin.notification.model.dto.NotificationInbox;
import com.newzkl.platform.plugin.notification.model.enums.NotificationEnum;
import com.newzkl.platform.plugin.notification.model.query.NotificationAdminQuery;
import com.newzkl.platform.plugin.notification.model.query.NotificationInboxQuery;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 站内信 DAO
 *
 * <p>接收方可见性条件集中在 {@code NotificationDAO.xml} 的 {@code visibleCondition} 片段, 收件列表、未读计数、
 * 单条读取与全部已读共用; 接收方参数 accountId、identityCode、identityJson 必填, clientJson 可为空</p>
 *
 * @author KC
 */
@Mapper
@Repository
public interface NotificationDAO extends BaseMapper<NotificationDO> {

    /**
     * 构建平台管理查询条件
     *
     * @param query 查询条件
     * @return lambda 查询包装器
     */
    default BaseLambdaQueryWrapper<NotificationDO> getLw(NotificationAdminQuery query) {
        BaseLambdaQueryWrapper<NotificationDO> lw = new BaseLambdaQueryWrapper<NotificationDO>()
                .notEmptyIn(NotificationDO::getId, query.getIdList())
                .notEmptyEq(NotificationDO::getStatus, query.getStatus())
                .notEmptyEq(NotificationDO::getScope, query.getScope())
                .notEmptyLike(NotificationDO::getTitle, query.getTitle())
                .betweenDate(NotificationDO::getCreateTime, query.getCreateTime());
        lw.orderByDesc(NotificationDO::getId);
        return lw;
    }

    /**
     * 按当前状态条件流转状态
     *
     * <p>以 {@code status = from} 作更新条件, 并发下只有一方成功; 发布写发布时间, 撤回写撤回时间</p>
     *
     * @param id   通知ID
     * @param from 期望的当前状态
     * @param to   目标状态
     * @param time 流转时间
     * @return 影响行数, 0 表示当前状态不符
     */
    default int transit(Long id, NotificationEnum.Status from, NotificationEnum.Status to, LocalDateTime time) {
        LambdaUpdateWrapper<NotificationDO> uw = new LambdaUpdateWrapper<NotificationDO>()
                .eq(NotificationDO::getId, id)
                .eq(NotificationDO::getStatus, from)
                .set(NotificationDO::getStatus, to)
                .set(NotificationDO::getUpdateTime, time);
        if (to == NotificationEnum.Status.PUBLISHED) {
            uw.set(NotificationDO::getPublishTime, time);
        } else if (to == NotificationEnum.Status.REVOKED) {
            uw.set(NotificationDO::getRevokeTime, time);
        }
        return this.update(null, uw);
    }

    /**
     * 分页查询接收方可见的通知
     *
     * @param page         分页
     * @param query        筛选条件
     * @param accountId    账号ID
     * @param identityCode 身份编码
     * @param identityJson 身份编码 JSON
     * @param clientJson   客户端编码 JSON, 可为空
     * @return 收件箱分页, 按发布时间倒序
     */
    Page<NotificationInbox> pageInbox(Page<NotificationInbox> page,
                                      @Param("q") NotificationInboxQuery query,
                                      @Param("accountId") Long accountId,
                                      @Param("identityCode") Long identityCode,
                                      @Param("identityJson") String identityJson,
                                      @Param("clientJson") String clientJson);

    /**
     * 统计接收方未读数
     *
     * @param accountId    账号ID
     * @param identityCode 身份编码
     * @param identityJson 身份编码 JSON
     * @param clientJson   客户端编码 JSON, 可为空
     * @return 未读数
     */
    long countUnread(@Param("accountId") Long accountId,
                     @Param("identityCode") Long identityCode,
                     @Param("identityJson") String identityJson,
                     @Param("clientJson") String clientJson);

    /**
     * 读取接收方可见的单条通知
     *
     * @param id           通知ID
     * @param accountId    账号ID
     * @param identityCode 身份编码
     * @param identityJson 身份编码 JSON
     * @param clientJson   客户端编码 JSON, 可为空
     * @return 通知, 不可见时返回 null
     */
    NotificationDO getVisible(@Param("id") Long id,
                              @Param("accountId") Long accountId,
                              @Param("identityCode") Long identityCode,
                              @Param("identityJson") String identityJson,
                              @Param("clientJson") String clientJson);

    /**
     * 列出接收方可见且未读的通知ID
     *
     * @param categoryCode 类别编码, 为空不限
     * @param accountId    账号ID
     * @param identityCode 身份编码
     * @param identityJson 身份编码 JSON
     * @param clientJson   客户端编码 JSON, 可为空
     * @return 通知ID列表
     */
    List<Long> listUnreadIds(@Param("categoryCode") Integer categoryCode,
                             @Param("accountId") Long accountId,
                             @Param("identityCode") Long identityCode,
                             @Param("identityJson") String identityJson,
                             @Param("clientJson") String clientJson);
}
