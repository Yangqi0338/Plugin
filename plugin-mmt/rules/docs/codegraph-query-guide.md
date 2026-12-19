# 代码核对指南

1. 确认目标子仓、分支和提交。`scm-home` 的子仓可以检出不同分支，聚合仓分支名不能代表每个子仓。
2. 在仓库根目录存在 `.codegraph/` 时，优先使用 `codegraph_explore` 或 `codegraph explore`。按符号查询入口、调用方、下游与影响范围。无索引时直接检查对应版本的源码。
3. 索引对应当前工作区。若目标分支与检出版本不同，使用 `git -C Base show <提交>:<仓内路径>` 等只读命令核实差异。索引未覆盖的路由配置、POM、SQL 或近期变更也需检查原文。
4. 记录目标版本、关键符号、证据和未确认的关系。代码改变后复核受影响的调用方。只在调用关系已经确认时更新链路图。

## 用户管理示例

在有索引的聚合仓根目录查询账号域的处理器和调用链。

```powershell
codegraph explore "AccountController aggPage identityDetail disableAccount AccountServiceImpl"
codegraph explore "ChannelController MemberController MemberIdentityPolicy customRegister"
```

同名类需要核对包路径。检查 `biz-account` 的 Controller、登录端与目标端、身份列表处理、查询范围和写入对象。区分插件里同名的 OpenAPI 接口。
