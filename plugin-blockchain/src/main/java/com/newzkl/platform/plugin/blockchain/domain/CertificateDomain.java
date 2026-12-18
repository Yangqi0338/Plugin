package com.newzkl.platform.plugin.blockchain.domain;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.plugin.blockchain.model.dto.CertificateDTO;
import com.newzkl.platform.plugin.blockchain.model.enums.CertificateType;
import com.newzkl.platform.plugin.blockchain.model.query.CertificateQuery;
import com.newzkl.platform.plugin.blockchain.model.res.CertificateRes;
import com.newzkl.platform.plugin.blockchain.model.res.CertificateStatusRes;

import java.util.List;

/**
 * 证书领域 (数字权益证书办理/审核/签发)
 *
 * @author noah
 */
public interface CertificateDomain {

    /**
     * 渠道商办理证书 (免填表, 上链信息取门店开通信息快照定格)
     *
     * <p>提交不生成证书编号, 上链成功后回写存证编号; 前置: 数字门店持有权需已开通数字门店,
     * 数据资源持有权需门店持有权证书已持有 (上链成功); 同类型申请中或已持有不允许重复办理,
     * 未通过证书重新办理复用刷新快照复位申请中</p>
     *
     * @param certType 证书类型
     */
    void submit(CertificateType certType);

    /**
     * 我的证书列表 (按登录渠道商, 两种证书类型各一条, 共两条)
     *
     * <p>展示状态由后端算好 (displayState), 待申请/待解锁为无证书记录派生态不落库</p>
     *
     * @return 列表出参, 每种证书类型固定一条
     */
    List<CertificateRes> myList();

    /**
     * 证书办理进度状态 (三步依赖: 开通数字门店 → 数字门店持有权证书 → 数据资源持有权证书)
     *
     * @return 三个布尔状态, 未登录全 false
     */
    CertificateStatusRes status();

    /**
     * 证书分页 (管理后台; 非平台侧圈定登录人数据)
     *
     * @param query 查询条件
     * @return 分页结果
     */
    IPage<CertificateDTO> page(CertificateQuery query);

    /**
     * 审核通过 (AUDITING→SUCCESS 同事务, 提交 certificate:issued 事件触发证书类型上链)
     *
     * @param id 证书 id
     */
    void pass(Long id);

    /**
     * 审核驳回 (AUDITING→FAIL, 记驳回原因; 驳回后渠道商可重新办理)
     *
     * @param id     证书 id
     * @param reason 驳回原因
     */
    void refuse(Long id, String reason);
}
