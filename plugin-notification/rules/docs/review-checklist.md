# pre Code Review 清单

- [ ] 本单元三份 rules 与所需 docs 已读取
- [ ] 入口、调用方、下游和影响范围有 CodeGraph 证据
- [ ] 分层边界与依赖方向正确
- [ ] 跨单元只经过 port/facade/公开契约
- [ ] 身份、权限、租户、状态转换和幂等已核实
- [ ] 异常、重试、事务、缓存和事件语义已核实
- [ ] Controller/Topic/Job 表已更新
- [ ] Mermaid 与代码关系一致
- [ ] 测试、编译、静态检查已执行
- [ ] FindBugs.md 已更新或明确无新增问题
