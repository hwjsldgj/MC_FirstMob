#!/usr/bin/env python3
"""下载冒烟测试用的 Carpet（假玩家支持），放进 run/mods。

只用于测试环境，不进入模组依赖，也不会被打包进发布 jar。
版本与 SHA-512 固定，避免 CI 随上游最新版漂移。

用法：
    python3 ci/fetch_carpet.py [--dest run/mods]
"""
import argparse
import hashlib
import os
import sys
import urllib.request

# 固定版本：Carpet 1.4.147 for Minecraft 1.21.1 / Fabric。
CARPET_VERSION = "1.4.147"
CARPET_VERSION_ID = "f2mvlGrg"
CARPET_FILENAME = "fabric-carpet-1.21-1.4.147+v240613.jar"
CARPET_SIZE = 1525027
CARPET_SHA512 = (
    "e6f33d13406796a34e7598d997113f25f7bea3e55f9d334b73842adda52b2c5d"
    "0a86b7b12ac812d7e758861e3f468bf201c6c710c40162bb79d6818938204151"
)
CARPET_URL = (
    f"https://cdn.modrinth.com/data/TQTTVgYE/versions/{CARPET_VERSION_ID}/{CARPET_FILENAME.replace('+', '%2B')}"
)
USER_AGENT = "hush-ci/0.1 (smoke test harness)"


def sha512(path: str) -> str:
    digest = hashlib.sha512()
    with open(path, "rb") as handle:
        for chunk in iter(lambda: handle.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def download(url: str, path: str) -> None:
    request = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
    temporary = path + ".part"
    digest = hashlib.sha512()
    try:
        with urllib.request.urlopen(request, timeout=180) as response, open(temporary, "wb") as handle:
            while True:
                chunk = response.read(1024 * 1024)
                if not chunk:
                    break
                handle.write(chunk)
                digest.update(chunk)
        if os.path.getsize(temporary) != CARPET_SIZE:
            raise RuntimeError(
                f"size mismatch: {os.path.getsize(temporary)} != {CARPET_SIZE}"
            )
        actual = digest.hexdigest()
        if actual.lower() != CARPET_SHA512.lower():
            raise RuntimeError(f"sha512 mismatch: {actual} != {CARPET_SHA512}")
        os.replace(temporary, path)
    finally:
        if os.path.exists(temporary):
            os.remove(temporary)


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--dest", default="run/mods")
    args = parser.parse_args()

    os.makedirs(args.dest, exist_ok=True)
    target = os.path.join(args.dest, CARPET_FILENAME)
    if os.path.exists(target) and os.path.getsize(target) == CARPET_SIZE:
        if sha512(target).lower() == CARPET_SHA512.lower():
            print(f"carpet: cached {target}")
            return 0
        print(f"carpet: cached file checksum mismatch, redownloading {target}", file=sys.stderr)
        os.remove(target)

    try:
        download(CARPET_URL, target)
    except (OSError, RuntimeError) as exc:
        print(f"carpet: download failed: {exc}", file=sys.stderr)
        return 1
    print(f"carpet: {CARPET_VERSION} -> {target} ({CARPET_SIZE} bytes)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
