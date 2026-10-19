# plugin-rule-template 维护说明

## 用途

plugin-rule-template 属于 **插件扩展域**。本文件面向人维护；AI 施工规则以同目录 SKILL.md 为准。

## 文档分层

- SKILL.md：触发条件、施工协议、能力路由、门禁和输出格式。
- rules/：本单元的架构补充、业务红线、问题清单。
- rules/docs/：本单元的详细参考、能力卡片、查询命令、评审和排障资料。

## 维护方式

新增能力先补 rules/docs/ 中的事实资料，再在 SKILL.md 的能力总览中登记入口。端点和 Mermaid 只写已由 CodeGraph 或源码确认的内容。规则变化同步本单元 rules/；安装副本由 building-scm/scripts/install-skills.ps1 分发。
