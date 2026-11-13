#!/usr/bin/env python3
"""扫描 getter/setter 缺 JavaDoc"""
import re
from pathlib import Path
from collections import defaultdict

def scan_file(filepath):
    """返回 [(line_no, method_signature), ...]"""
    try:
        lines = filepath.read_text(encoding='utf-8').splitlines()
    except:
        return []

    missing = []
    prev_line = ""

    for i, line in enumerate(lines, 1):
        # 跳过 JavaDoc 注释行
        if re.match(r'^\s*/\*\*', line) or re.match(r'^\s*\*', line):
            prev_line = line
            continue

        # 匹配 public xxx getXxx() / setXxx(...)
        match = re.match(r'^\s*public\s+\S+\s+(get|set)[A-Z]\w*\s*\(', line)
        if match:
            # 检查前一行是否为 JavaDoc 结束
            if not re.search(r'\*/', prev_line):
                missing.append((i, line.strip()))

        prev_line = line

    return missing

def main():
    root = Path('.')
    results = defaultdict(list)

    for java_file in root.rglob('*.java'):
        # 跳过 target/ 编译产物
        if 'target' in java_file.parts:
            continue

        missing = scan_file(java_file)
        if missing:
            results[str(java_file)] = missing

    # 按文件输出
    total = 0
    for filepath in sorted(results.keys()):
        print(f"\n{filepath}:")
        for line_no, signature in results[filepath]:
            print(f"  {line_no}: {signature}")
            total += 1

    print(f"\n总计: {total} 个方法缺 JavaDoc")

if __name__ == '__main__':
    main()
