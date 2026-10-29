package com.newzkl.platform.plugin.blockchain.domain;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.plugin.blockchain.model.dto.BlockEvidenceDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.EvidenceVerifyDTO;
import com.newzkl.platform.plugin.blockchain.model.dto.EvidenceVerifyLogDTO;
import com.newzkl.platform.plugin.blockchain.model.query.EvidenceQuery;

import java.util.List;

/**
 * 知链存证领域端口
 *
 * @author noah
 */
public interface EvidenceDomain {

    /**
     * 发送前幂等创建一条待上链记录
     *
     * <p>按 (bizType, bizNo) 判重: 已存在返回 false 且不重复插入(重发场景);
     * 记录创建失败抛异常, 由调用方决定是否阻断发送</p>
     *
     * @param record 待上链记录(含 bizType/bizNo/summary)
     * @return 首次创建返回 true, 已存在返回 false
     */
    boolean preEvidence(BlockEvidenceDTO record);

    /**
     * 扣费段: 拉取待上链记录并推进到上链中
     *
     * <p>逐条 解析费用 → CAS(WAIT→CHAINING, 落 fee_cent) → 收费场景扣链账户费用;
     * CAS 先于扣费(决策: CAS 后扣费前崩溃 = 免费上链, 不双重扣费);
     * 余额不足置 FAIL 终态(钱未动不返还); 免费(record 无费用)直接推进零动账</p>
     *
     * @param limit 限量
     * @return 推进到上链中的条数
     */
    int chargeWaiting(int limit);

    /**
     * 拉取上链中记录列表
     *
     * @param limit 限量
     * @return CHAINING 状态记录列表
     */
    List<BlockEvidenceDTO> listChaining(int limit);

    /**
     * 处理一条待上链记录
     *
     * @param record 待上链记录
     * @return true=本实例处理完成; false=被跳过
     */
    boolean process(BlockEvidenceDTO record);

    /**
     * 记录一次存证处理失败
     *
     * <p>重试次数 +1 并记录失败原因; 达到重试上限置 FAIL 终态, 否则回 WAIT 等待下轮。
     * 链上可能已提交成功, 重试经链上预查短路, 不会重复上链</p>
     *
     * @param id       记录 id
     * @param reason   失败原因
     */
    void markFail(Long id, String reason);

    /**
     * 手动重新上链 (上链失败 → 上链成功, 同步)
     *
     * <p>数据权限: 非平台 (平台管理员/平台员工之外) 仅可操作自己链账户的记录,
     * 越权统一报「存证记录不存在」防探测</p>
     *
     * <p>一次请求内完成 扣费(按 fee_cent, 单号加 -MR 后缀防财务域查重) → 上链 → 回填 SUCCESS
     * 与业务冗余; 数据库事务包住扣费与本地写(钱包扣费为本地 REQUIRED, 加入同一事务):
     * 余额不足抛业务异常(事务回滚, 钱未动, 留 FAIL); 上链提交失败同样整体回滚 ——
     * 扣款随事务冲销, 无需返还, 记录保持 FAIL 可再次手动重试, 抛带原因的业务异常</p>
     *
     * @param id 存证记录 id
     */
    void manualRetry(Long id);

    /**
     * 链上核验 (已上链 → 已核验, 同步)
     *
     * <p>数据权限口径同 {@link #manualRetry(Long)}</p>
     *
     * <p>按存证记录回查链上交易 hash, 与本地回执一致则 CAS(SUCCESS→VERIFIED) 推进终态;
     * 链上未查到或 hash 不一致抛业务异常, 记录保持已上链。已核验记录重复核验为查询语义,
     * 直接返回核验结果不回查链; 仅已上链(SUCCESS)记录可核验, 其余状态抛业务异常。
     * 核验通过(含查询语义)按存证编号 upsert 一条核验历史, 重复核验刷新核验时间</p>
     *
     * @param id 存证记录 id
     * @return 核验结果 (核验结果卡片字段; 区块高度/存证主体数据源未接返回 null)
     */
    EvidenceVerifyDTO verify(Long id);

    /**
     * 最近上链成功记录 (含已核验, 按上链时间倒序取前 10 条, 圈定当前登录人链账户)
     *
     * <p>登录态在领域内自取 (accountId 取登录态, 客户类型由登录身份换算链账户口径),
     * 调用方零参数; 身份未映射仅按 accountId 圈定</p>
     *
     * @return 上链成功记录列表 (核验页快捷试例)
     */
    List<BlockEvidenceDTO> listRecentChained();

    /**
     * 核验历史最新记录 (按核验时间倒序取前 10 条, 圈定当前登录人链账户)
     *
     * <p>登录态在领域内自取, 口径同 {@link #listRecentChained()}</p>
     *
     * @return 核验历史记录列表 (核验页历史记录快捷入口)
     */
    List<EvidenceVerifyLogDTO> listRecentVerifyLogs();

    /**
     * 按筛选条件分页查存证记录
     *
     * <p>数据权限: 平台 (平台管理员/平台员工) 查全量; 其余身份强制圈定自己链账户
     * (accountId 整体覆写, 无登录态回空分页)</p>
     *
     * @param query 筛选条件 (bizType/bizNo/evidenceNo/userId, 含分页参数)
     * @return 存证记录分页
     */
    IPage<BlockEvidenceDTO> pageByQuery(EvidenceQuery query);
}
