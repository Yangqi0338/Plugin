# Plugin 项目规范入口

每个 `plugin-*` Maven 子项目根目录都有 `SKILL.md`、`DESIGN.md` 和 `rules/`。进入插件后先读本地规则与技能，再读取 Base 全局规则；规则目录不会被 Agent 自动读取，必须显式执行。

CodeGraph 是代码关系查询首选。索引未同步时不得用旧关系判断跨仓调用；代码修改后必须重新查询并记录证据。
