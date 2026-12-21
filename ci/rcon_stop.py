#!/usr/bin/env python3
"""向无头服务端发一条 RCON 命令，用于冒烟测试结束后优雅停服。

用法：rcon_stop.py <host> <port> <password> <command>
只用标准库（socket/struct），CI 的 ubuntu-latest 自带 python3。
"""
import sys
import time

from rcon import Rcon


def main() -> int:
    if len(sys.argv) != 5:
        print(__doc__, file=sys.stderr)
        return 2
    host, port, password, command = sys.argv[1], int(sys.argv[2]), sys.argv[3], sys.argv[4]
    deadline = time.time() + 30
    while True:
        try:
            with Rcon(host, port, password, timeout=30.0) as client:
                client.command(command)
            print(f"rcon: sent {command!r} to {host}:{port}")
            return 0
        except OSError as exc:
            if time.time() >= deadline:
                print(f"rcon: giving up: {exc}", file=sys.stderr)
                return 1
            time.sleep(1)


if __name__ == "__main__":
    sys.exit(main())
