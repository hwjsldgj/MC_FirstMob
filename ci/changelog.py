#!/usr/bin/env python3
"""变更片段工具：开发期只写 changelog.d/ 片段，发版时合并进 CHANGELOG.md。

用法：
    python ci/changelog.py new docs "改了什么"
    python ci/changelog.py notes [--out build/release-notes.md]
    python ci/changelog.py release --version 0.1.0 [--date 2026-12-20] [--write]

`new` 与 `notes` 不读取 CHANGELOG.md；只有 `release` 在发版时读取并改写它。
"""
from __future__ import annotations

import argparse
import datetime
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
FRAG_DIR = ROOT / "changelog.d"
CHANGELOG = ROOT / "CHANGELOG.md"

for _stream in (sys.stdout, sys.stderr):
    try:
        _stream.reconfigure(encoding="utf-8")
    except (AttributeError, ValueError):
        pass

# 顺序即 CHANGELOG 的章节顺序
KINDS = [
    ("added", "新增"),
    ("fixed", "修复"),
    ("changed", "调整"),
    ("engineering", "工程"),
    ("docs", "文档"),
]
KIND_NAMES = {key: title for key, title in KINDS}
UNRELEASED = "## 未发布"
TEMPLATE = f"{UNRELEASED}\n\n（发版时由 `ci/changelog.py release` 冻结，平时只写 `changelog.d/` 片段。）\n\n"


def fragments() -> list[Path]:
    if not FRAG_DIR.is_dir():
        return []
    return sorted(p for p in FRAG_DIR.glob("*.md") if p.name != "README.md")


def kind_of(path: Path) -> str:
    parts = path.stem.split("-")
    for kind, _ in KINDS:
        if kind in parts:
            return kind
    return "changed"


def collect() -> dict[str, list[str]]:
    grouped: dict[str, list[str]] = {key: [] for key, _ in KINDS}
    for path in fragments():
        body = [
            line.rstrip()
            for line in path.read_text(encoding="utf-8").splitlines()
            if line.strip().startswith("- ")
        ]
        grouped[kind_of(path)].extend(body)
    return grouped


def render(grouped: dict[str, list[str]]) -> str:
    blocks = []
    for key, title in KINDS:
        items = grouped.get(key) or []
        if items:
            blocks.append("\n".join([f"### {title}", *items]))
    return "\n\n".join(blocks)


def write(path: Path, text: str) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("w", encoding="utf-8", newline="\n") as handle:
        handle.write(text)


def cmd_new(args: argparse.Namespace) -> int:
    if args.kind not in KIND_NAMES:
        print(f"未知分类：{args.kind}（可选：{', '.join(KIND_NAMES)}）", file=sys.stderr)
        return 2
    text = args.text.strip()
    if not text:
        print("片段内容为空", file=sys.stderr)
        return 2
    if not text.startswith("- "):
        text = f"- {text}"
    stamp = datetime.datetime.now().strftime("%Y-%m-%d-%H%M")
    target = FRAG_DIR / f"{stamp}-{args.kind}.md"
    index = 1
    while target.exists():
        index += 1
        target = FRAG_DIR / f"{stamp}-{args.kind}-{index}.md"
    write(target, text + "\n")
    print(target.relative_to(ROOT).as_posix())
    return 0


def cmd_notes(args: argparse.Namespace) -> int:
    body = render(collect())
    if not body:
        print("没有待合并的片段（changelog.d/ 为空）", file=sys.stderr)
        return 1
    if args.out:
        write(Path(args.out), body + "\n")
        print(f"写入 {args.out}")
    else:
        print(body)
    return 0


def split_sections(body: str) -> tuple[list[str], list[tuple[str, list[str]]]]:
    """把「未发布」正文拆成（前言行, [(小节标题, 条目)])。"""
    preamble: list[str] = []
    sections: list[tuple[str, list[str]]] = []
    title: str | None = None
    items: list[str] = []
    for line in body.splitlines():
        if line.startswith("### "):
            if title is None:
                preamble = [l for l in items if l.strip()]
            else:
                sections.append((title, [l for l in items if l.strip()]))
            title = line[4:].strip()
            items = []
        else:
            items.append(line)
    if title is None:
        preamble = [l for l in items if l.strip()]
    else:
        sections.append((title, [l for l in items if l.strip()]))
    return preamble, sections


def merge_into(existing: str, grouped: dict[str, list[str]]) -> str:
    """把片段条目并进已有小节；缺失的小节按 KINDS 顺序补在后面。"""
    preamble, sections = split_sections(existing)
    order = {title: index for index, (_, title) in enumerate(KINDS)}
    known: dict[str, list[str]] = {}
    extra: list[tuple[str, list[str]]] = []
    for title, items in sections:
        if title in order:
            known[title] = items
        else:
            extra.append((title, items))
    for key, title in KINDS:
        if grouped.get(key):
            known[title] = known.get(title, []) + grouped[key]
    blocks: list[str] = []
    if preamble:
        blocks.append("\n".join(preamble))
    for _, title in sorted(KINDS, key=lambda pair: order[pair[1]]):
        if known.get(title):
            blocks.append("\n".join([f"### {title}", *known[title]]))
    for title, items in extra:
        if items:
            blocks.append("\n".join([f"### {title}", *items]))
    return "\n\n".join(blocks)


def cmd_release(args: argparse.Namespace) -> int:
    body = render(collect())
    if not body:
        print("没有待合并的片段，先补 changelog.d/ 再发版", file=sys.stderr)
        return 1
    if not CHANGELOG.is_file():
        print("找不到 CHANGELOG.md", file=sys.stderr)
        return 1

    text = CHANGELOG.read_text(encoding="utf-8")
    start = text.find(UNRELEASED)
    if start < 0:
        print("CHANGELOG.md 缺少「## 未发布」小节", file=sys.stderr)
        return 1
    next_heading = text.find("\n## ", start + len(UNRELEASED))
    end = len(text) if next_heading < 0 else next_heading + 1

    head = text[:start]
    existing = text[start + len(UNRELEASED):end].strip()
    frozen_body = merge_into(existing, collect())
    frozen = f"## {args.version} · {args.date}\n\n{frozen_body}\n\n"
    tail = text[end:]
    updated = f"{head}{TEMPLATE}{frozen}{tail.lstrip()}"

    if not args.write:
        print(f"[预览] 将冻结 {len(fragments())} 个片段到「{args.version}」；加 --write 才落盘")
        print(frozen)
        return 0

    CHANGELOG.write_text(updated, encoding="utf-8", newline="\n")
    removed = 0
    for path in fragments():
        path.unlink()
        removed += 1
    print(f"已写入 CHANGELOG.md，清空 {removed} 个片段")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description="changelog.d 片段工具")
    sub = parser.add_subparsers(dest="command", required=True)

    p_new = sub.add_parser("new", help="新增一个片段（不读 CHANGELOG）")
    p_new.add_argument("kind", choices=list(KIND_NAMES))
    p_new.add_argument("text")
    p_new.set_defaults(func=cmd_new)

    p_notes = sub.add_parser("notes", help="合并片段为发布说明（不读 CHANGELOG）")
    p_notes.add_argument("--out")
    p_notes.set_defaults(func=cmd_notes)

    p_release = sub.add_parser("release", help="把片段冻结为 CHANGELOG 的新版本")
    p_release.add_argument("--version", required=True)
    p_release.add_argument("--date", default=datetime.date.today().isoformat())
    p_release.add_argument("--write", action="store_true")
    p_release.set_defaults(func=cmd_release)

    args = parser.parse_args()
    return args.func(args)


if __name__ == "__main__":
    sys.exit(main())
