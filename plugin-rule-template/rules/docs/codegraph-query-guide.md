# CodeGraph 查询手册

## 固定顺序

1. codegraph status <仓库根>
2. 有 Pending Changes 时执行 codegraph sync <仓库根>
3. codegraph explore <入口或业务对象> -p <仓库根>
4. codegraph callers <符号> -p <仓库根>
5. codegraph callees <符号> -p <仓库根>
6. codegraph impact <符号> -p <仓库根>

## 必须记录

记录查询时间、仓库根、目标符号、返回的入口/调用方/下游、跨单元边界和未解析关系。Mermaid 只能根据这些结果更新。

## 降级规则

CodeGraph 没有索引、结果为空或无法表达配置/SQL 字符串时，才用 rg 或源码阅读；报告必须说明降级原因和未验证部分。
