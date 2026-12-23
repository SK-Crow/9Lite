#!/usr/bin/env python3
"""Send input events to the 9Lite Android shim's loopback input server.

Usage: input.py PORT CMD [ARGS...]
  move X Y                cursor move (touch)
  click X Y [left|right|middle]
  drag X1 Y1 X2 Y2
  char C                  typed character (KEY_TYPED)
  key CHAR CODE DOWN      AWT key press/release (DOWN=1/0)
  text STRING             typed characters
"""
import socket
import struct
import sys
import time

LEFT = 1024
MIDDLE = 2048
RIGHT = 4096


def send(sock, t, a=0, b=0, c=0, d=0):
    sock.sendall(struct.pack(">5i", t, a, b, c, d))


def main():
    port = int(sys.argv[1])
    cmd = sys.argv[2]
    args = sys.argv[3:]
    sock = socket.create_connection(("127.0.0.1", port), timeout=5)
    if cmd == "move":
        send(sock, 1003, int(args[0]), int(args[1]), 0)
    elif cmd == "click":
        x, y = int(args[0]), int(args[1])
        which = args[2] if len(args) > 2 else "left"
        mask = {"left": LEFT, "middle": MIDDLE, "right": RIGHT}[which]
        send(sock, 1003, x, y, 0)
        time.sleep(0.08)
        send(sock, 1006, mask, 1, 0)
        time.sleep(0.08)
        send(sock, 1006, mask, 0, 0)
    elif cmd == "drag":
        x1, y1, x2, y2 = map(int, args[:4])
        send(sock, 1003, x1, y1, 0)
        time.sleep(0.05)
        send(sock, 1006, LEFT, 1, 0)
        steps = 12
        for i in range(1, steps + 1):
            send(sock, 1003, x1 + (x2 - x1) * i // steps, y1 + (y2 - y1) * i // steps, 0)
            time.sleep(0.02)
        send(sock, 1006, LEFT, 0, 0)
    elif cmd == "char":
        send(sock, 1000, ord(args[0][0]))
    elif cmd == "key":
        code = int(args[1])
        down = int(args[2])
        send(sock, 1005, ord(args[0][0]), code, down)
    elif cmd == "text":
        for ch in args[0]:
            send(sock, 1000, ord(ch))
            time.sleep(0.03)
    else:
        raise SystemExit("unknown command " + cmd)
    time.sleep(0.1)
    sock.close()


if __name__ == "__main__":
    main()
