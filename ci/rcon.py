#!/usr/bin/env python3
"""最小的 Minecraft RCON 客户端（标准库），供冒烟脚本复用。

服务端在生成区块时可能卡顿几秒，socket 读写超时默认给足 30 秒。
命令回包可能按 Minecraft 规则拆成多个同 id 的包，这里统一重组。
"""
import socket
import struct

AUTH_TYPE = 3
COMMAND_TYPE = 2
RESPONSE_TYPE = 0
AUTH_RESPONSE_TYPE = 2
FRAGMENT_BODY_BYTES = 4096


class Rcon:
    def __init__(self, host: str, port: int, password: str, timeout: float = 30.0):
        self._socket = socket.create_connection((host, port), timeout=timeout)
        self._socket.settimeout(timeout)
        self._request_id = 1
        self._socket.sendall(self._packet(AUTH_TYPE, password))
        response_id, response_type, _ = self._recv_packet_bodies()
        if response_id == -1:
            self.close()
            raise OSError("rcon authentication failed")
        if response_id != self._request_id:
            self.close()
            raise OSError(f"rcon authentication response id mismatch: {response_id}")
        if response_type not in (AUTH_RESPONSE_TYPE, RESPONSE_TYPE):
            self.close()
            raise OSError(f"rcon authentication response type mismatch: {response_type}")

    def close(self) -> None:
        try:
            self._socket.close()
        except OSError:
            pass

    def __enter__(self) -> "Rcon":
        return self

    def __exit__(self, *_exc) -> None:
        self.close()

    def command(self, command: str) -> str:
        """发一条命令，拼接同 id 的分包后返回正文（可能为空串）。"""
        self._request_id += 1
        request_id = self._request_id
        self._socket.sendall(self._packet(COMMAND_TYPE, command))
        response_id, response_type, chunks = self._recv_packet_bodies()
        if response_id != request_id:
            raise OSError(f"rcon response id mismatch: expected {request_id}, got {response_id}")
        if response_type != RESPONSE_TYPE:
            raise OSError(f"rcon response type mismatch: expected {RESPONSE_TYPE}, got {response_type}")
        return b"".join(chunks).decode("utf-8", "replace")

    def _packet(self, packet_type: int, body: str) -> bytes:
        payload = struct.pack("<ii", self._request_id, packet_type) + body.encode("utf-8") + b"\x00\x00"
        return struct.pack("<i", len(payload)) + payload

    def _recv_packet_bodies(self) -> tuple[int, int, list[bytes]]:
        """读取一组同 id/type 的响应包。

        Minecraft 把超过 4096 字节的正文切成连续的同 id 包（每包最大 4096 字节），
        最后一个包用短包（含可能的空包）收尾；满包意味着后面还可能有同组分包。
        先按字节拼接再解码，避免 UTF-8 多字节字符被切在两个包之间时损坏。
        """
        chunks: list[bytes] = []
        expected_id: int | None = None
        expected_type: int | None = None
        while True:
            payload = self._recv()
            if len(payload) < 10:
                raise OSError(f"rcon packet too short: {len(payload)} bytes")
            response_id, response_type = struct.unpack("<ii", payload[:8])
            if payload[-2:] != b"\x00\x00":
                raise OSError("rcon packet missing null terminator")
            if expected_id is None:
                expected_id, expected_type = response_id, response_type
            elif response_id != expected_id or response_type != expected_type:
                raise OSError(
                    "rcon fragmented response mismatch: "
                    f"expected id={expected_id} type={expected_type}, got id={response_id} type={response_type}"
                )
            body = payload[8:-2]
            if len(body) > FRAGMENT_BODY_BYTES:
                raise OSError(f"rcon response fragment too large: {len(body)} bytes")
            chunks.append(body)
            if len(body) < FRAGMENT_BODY_BYTES:
                return expected_id, expected_type, chunks

    def _recv(self) -> bytes:
        (length,) = struct.unpack("<i", self._recv_exact(4))
        if length < 10 or length > FRAGMENT_BODY_BYTES + 12:
            raise OSError(f"invalid rcon packet length: {length}")
        return self._recv_exact(length)

    def _recv_exact(self, size: int) -> bytes:
        data = b""
        while len(data) < size:
            chunk = self._socket.recv(size - len(data))
            if not chunk:
                raise OSError("connection closed")
            data += chunk
        return data
