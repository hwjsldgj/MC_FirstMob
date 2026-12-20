#!/usr/bin/env python3
"""向服务端发一条或多条 RCON 命令并打印回包。

用法：
    rcon_cmd.py <host> <port> <password> <command> [<command> ...]
    rcon_cmd.py <host> <port> <password> --file <path>

`--file` 从 UTF-8 文本读命令，一行一条，忽略空行与 `#` 开头的注释；
适合含引号/NBT 的长命令，避开 shell 转义。

只用标准库，CI 的 ubuntu-latest 自带 python3。
回包按行打印到 stdout，供 CI 断言或本地排查。
"""
import sys
import time

from rcon import Rcon

CONNECT_TIMEOUT_SECONDS = 30.0
RETRY_SECONDS = 30


def run(host: str, port: int, password: str, commands: list[str]) -> int:
    deadline = time.time() + RETRY_SECONDS
    while True:
        try:
            client = Rcon(host, port, password, timeout=CONNECT_TIMEOUT_SECONDS)
            break
        except OSError as exc:
            if time.time() >= deadline:
                print(f"rcon: connect failed: {exc}", file=sys.stderr)
                return 1
            time.sleep(1)

    with client:
        try:
            for command in commands:
                body = client.command(command)
                print(f"> {command}")
                print(body)
        except OSError as exc:
            print(f"rcon: command failed: {exc}", file=sys.stderr)
            return 1
    return 0


def main() -> int:
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    if len(sys.argv) < 5:
        print(__doc__, file=sys.stderr)
        return 2
    host, port, password = sys.argv[1], int(sys.argv[2]), sys.argv[3]
    args = sys.argv[4:]
    if args[0] == "--file":
        if len(args) != 2:
            print(__doc__, file=sys.stderr)
            return 2
        with open(args[1], encoding="utf-8-sig") as handle:
            commands = [line.strip() for line in handle if line.strip() and not line.lstrip().startswith("#")]
    else:
        commands = args
    return run(host, port, password, commands)


if __name__ == "__main__":
    sys.exit(main())
