"""Just enough of the Minecraft protocol to ask a server for its status and to start a login."""
import hashlib
import json
import socket
import struct
import time
import uuid
import zlib


def offline_uuid(name):
    return uuid.UUID(bytes=hashlib.md5(f"OfflinePlayer:{name}".encode()).digest(), version=3)


def varint(value):
    value &= 0xFFFFFFFF
    out = bytearray()
    while value > 0x7F:
        out.append(value & 0x7F | 0x80)
        value >>= 7
    out.append(value)
    return bytes(out)


def string(text):
    data = text.encode()
    return varint(len(data)) + data


def take_varint(data):
    value = 0
    for index, byte in enumerate(data):
        value |= (byte & 0x7F) << 7 * index
        if not byte & 0x80:
            return value, data[index + 1:]
    raise ValueError("truncated varint")


def take_string(data):
    length, data = take_varint(data)
    return data[:length].decode(), data[length:]


class Connection:
    def __init__(self, port):
        self.port = port
        self.socket = socket.create_connection(("127.0.0.1", port), 10)
        self.socket.settimeout(20)
        self.compressed = False

    def __enter__(self):
        return self

    def __exit__(self, *_):
        self.socket.close()

    def _read(self, length):
        data = b""
        while len(data) < length:
            chunk = self.socket.recv(length - len(data))
            if not chunk:
                raise ConnectionError("the server closed the connection")
            data += chunk
        return data

    def handshake(self, protocol, state):
        self.send(0, varint(protocol) + string("localhost") + struct.pack(">H", self.port) + varint(state))

    def send(self, packet, data=b""):
        body = (varint(0) if self.compressed else b"") + varint(packet) + data
        self.socket.sendall(varint(len(body)) + body)

    def receive(self):
        length = b""
        while not length or length[-1] & 0x80:
            length += self._read(1)
        data = self._read(take_varint(length)[0])
        # 26.4 still answers the login uncompressed after announcing compression.
        if self.compressed and data[0] != 2:
            size, data = take_varint(data)
            if size:
                data = zlib.decompress(data)
        return take_varint(data)


def status(port):
    """The server list entry, with the description flattened to text."""
    with Connection(port) as connection:
        connection.handshake(-1, 1)
        connection.send(0)
        answer = json.loads(take_string(connection.receive()[1])[0])
    description = answer["description"]
    answer["description"] = description if isinstance(description, str) else description.get("text", "")
    return answer


def login(port, name):
    """("accepted", uuid), ("kicked", reason) or ("online", None) if the server wants to authenticate."""
    protocol = status(port)["version"]["protocol"]
    for _ in range(4 if protocol == 340 else 0):
        try:
            return _login(port, protocol, name)
        except ConnectionError:
            # Forge 1.12.2 may switch the connection to play before the login answer is written,
            # which drops the client. That race is Forge's own, so only a repeated failure counts.
            print(f"  retrying the login of {name}: Forge dropped the connection", flush=True)
            time.sleep(2)
    return _login(port, protocol, name)


def _login(port, protocol, name):
    body = string(name)
    if protocol >= 764:  # 1.20.2
        body += offline_uuid(name).bytes
    elif protocol >= 759:  # 1.19, with an absent chat key before 1.19.3
        body += (b"\0" if protocol < 761 else b"") + b"\1" + offline_uuid(name).bytes
    with Connection(port) as connection:
        connection.handshake(protocol, 2)
        connection.send(0, body)
        while True:
            packet, data = connection.receive()
            if packet == 0:
                return "kicked", take_string(data)[0]
            if packet == 1:
                return "online", None
            if packet == 2:
                if protocol == 340:
                    # Let Forge 1.12.2 install its play handler before closing the probe.
                    connection.receive()
                return "accepted", uuid.UUID(bytes=data[:16]) if protocol >= 735 else uuid.UUID(take_string(data)[0])
            if packet == 3:
                connection.compressed = True
            elif packet == 4:  # a mod's login query, which a vanilla client does not understand
                connection.send(2, varint(take_varint(data)[0]) + b"\0")
            else:
                raise ValueError(f"unexpected login packet {packet}")
