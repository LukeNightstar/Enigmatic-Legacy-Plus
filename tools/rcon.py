"""Send one command over Minecraft RCON and print the reply. Usage: rcon.py <port> <password> <command>"""
import socket
import struct
import sys

AUTH, COMMAND, END_MARKER = 3, 2, 0


def send(sock, request_id, kind, body):
    payload = struct.pack("<ii", request_id, kind) + body.encode("utf-8") + b"\x00\x00"
    sock.sendall(struct.pack("<i", len(payload)) + payload)


def read_exact(sock, n):
    data = b""
    while len(data) < n:
        chunk = sock.recv(n - len(data))
        if not chunk:
            raise ConnectionError("RCON connection closed")
        data += chunk
    return data


def receive(sock):
    (length,) = struct.unpack("<i", read_exact(sock, 4))
    request_id, _ = struct.unpack("<ii", read_exact(sock, 8))
    body = read_exact(sock, length - 8)[:-2]
    return request_id, body.decode("utf-8", errors="replace")


def main():
    port, password, command = int(sys.argv[1]), sys.argv[2], " ".join(sys.argv[3:])
    with socket.create_connection(("127.0.0.1", port), timeout=30) as sock:
        send(sock, 1, AUTH, password)
        if receive(sock)[0] == -1:
            sys.exit("RCON authentication failed")
        send(sock, 2, COMMAND, command)
        # A long reply arrives as several packets with nothing marking the last one. The server sends every packet of
        # a reply before it reads the next request, so an unknown request sent after the first packet arrives gets its
        # answer right after the last one. Sending it earlier fails: the server drops a read holding two packets.
        reply = [receive(sock)[1]]
        send(sock, 3, END_MARKER, "")
        while True:
            request_id, body = receive(sock)
            if request_id == 3:
                break
            reply.append(body)
        text = "".join(reply)
        print(text if text.endswith("\n") or not text else text + "\n", end="")


if __name__ == "__main__":
    main()
