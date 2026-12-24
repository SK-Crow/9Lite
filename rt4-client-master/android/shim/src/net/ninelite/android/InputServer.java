package net.ninelite.android;

import com.github.caciocavallosilano.cacio.ctc.CTCAndroidInput;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;

/**
 * Loopback input server. The Android view connects and sends 5 native-order ints per event:
 * (type, a, b, c, d), passed straight to Cacio's CTCAndroidInput.receiveData:
 *   1000 CHAR          (char)
 *   1003 CURSOR_POS    (x, y, hardware)
 *   1005 KEY           (char, awtKeyCode, down)
 *   1006 MOUSE_BUTTON  (awtButtonMask, down, hardware)
 *   1007 SCROLL        (notches)
 *   1100 PINCH_ZOOM    (factor * 100000, previous/current finger distance)
 */
final class InputServer extends Thread {
    private final int port;
    private int received;
    private int lastX;
    private int lastY;
    private boolean chatBarTap;
    private boolean chatBarDrag;
    private long lastLeftDownMs;
    private int lastLeftDownX;
    private int lastLeftDownY;
    private boolean swallowLeftRelease;

    InputServer(int port) {
        super("input-server");
        this.port = port;
    }

    @Override
    public void run() {
        try (ServerSocket server = new ServerSocket()) {
            server.setReuseAddress(true);
            server.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port));
            System.out.println("[9lite-android] input server on 127.0.0.1:" + port);
            while (true) {
                Socket socket = server.accept();
                socket.setTcpNoDelay(true);
                System.out.println("[9lite-android] input client connected");
                try {
                    handle(socket);
                } catch (EOFException eof) {
                    System.out.println("[9lite-android] input client closed");
                } catch (IOException e) {
                    System.out.println("[9lite-android] input connection error: " + e);
                } finally {
                    try {
                        socket.close();
                    } catch (IOException ignored) {
                    }
                }
            }
        } catch (Throwable t) {
            System.err.println("[9lite-android] InputServer stopped");
            t.printStackTrace();
        }
    }

    /** The canvas point for a virtual-screen point, or null when the canvas is not found. */
    private int[] canvasPoint(int vx, int vy) {
        for (java.awt.Window w : java.awt.Window.getWindows()) {
            if (!w.isShowing() || !(w instanceof java.awt.Frame)) {
                continue;
            }
            java.awt.Component canvas = InputFocus.findCanvas(w);
            if (canvas == null) {
                continue;
            }
            java.awt.Point p = canvas.getLocationOnScreen();
            return new int[] {vx - p.x, vy - p.y};
        }
        return null;
    }

    private boolean tapChatBar() {
        int[] p = canvasPoint(lastX, lastY);
        return p != null && rt4.InterfaceList.chatScrollbarTap(p[0], p[1]);
    }

    private boolean dragChatBar() {
        int[] p = canvasPoint(lastX, lastY);
        if (p == null) {
            return false;
        }
        return rt4.InterfaceList.chatScrollbarDrag(p[1]);
    }

    private void handle(Socket socket) throws IOException {
        DataInputStream in = new DataInputStream(new BufferedInputStream(socket.getInputStream(), 256));
        while (true) {
            int type = in.readInt();
            int a = in.readInt();
            int b = in.readInt();
            int c = in.readInt();
            int d = in.readInt();
            received++;
            if (received <= 12) {
                System.out.println("[9lite-android] input #" + received + ": " + type + " " + a + " " + b + " " + c + " " + d);
            }
            if (type == 1003) {
                lastX = a;
                lastY = b;
                if (chatBarDrag && dragChatBar()) {
                    continue;
                }
            } else if (type == 1006) {
                // The chat scrollbar is drawn by script components, so the client's own
                // scrollbar code never sees touch on it. Route single-finger taps (left
                // press/release) and drags (the view's drag uses the middle button) on it
                // to the chat scroll helper; Cacio is not given those presses.
                final boolean down = b != 0;
                if (down && a == 1024 && tapChatBar()) {
                    chatBarTap = true;
                    continue;
                }
                if (!down && chatBarTap) {
                    chatBarTap = false;
                    continue;
                }
                if (down && a == 2048 && tapChatBar()) {
                    chatBarDrag = true;
                    continue;
                }
                if (!down && chatBarDrag) {
                    chatBarDrag = false;
                    continue;
                }
                // A second left tap close in time and place on the game view toggles
                // run (OSRS Mobile parity). The second press and its release are not
                // given to Cacio, so the tap does not also click the game.
                if (down && a == 1024) {
                    final long now = System.nanoTime() / 1000000L;
                    final int dx = lastX - lastLeftDownX;
                    final int dy = lastY - lastLeftDownY;
                    if (lastLeftDownMs != 0L && now - lastLeftDownMs <= 350L
                        && dx * dx + dy * dy <= 48 * 48) {
                        int[] p = canvasPoint(lastX, lastY);
                        if (p != null && rt4.DoubleTapRun.toggleAt(p[0], p[1])) {
                            swallowLeftRelease = true;
                            lastLeftDownMs = 0L;
                            continue;
                        }
                    }
                    lastLeftDownMs = now;
                    lastLeftDownX = lastX;
                    lastLeftDownY = lastY;
                } else if (!down && a == 1024 && swallowLeftRelease) {
                    swallowLeftRelease = false;
                    continue;
                } else if (down) {
                    lastLeftDownMs = 0L;
                }
            } else if (type == 1007) {
                // Wheel over the 9Lite Swing sidebar scrolls its panel; Cacio would send
                // the event to the game canvas instead.
                if (SidebarScroll.contains(lastX, lastY)) {
                    SidebarScroll.scrollAsync(lastX, lastY, a);
                    continue;
                }
                // Wheel over the chatbox scrolls the chat history (the chatbox script
                // swallows the wheel without moving it).
                if (rt4.InterfaceList.isOverChatBox(lastX, lastY)) {
                    rt4.InterfaceList.scrollChatBox(a);
                    continue;
                }
            } else if (type == 1100) {
                rt4.Camera.addPinchZoom(a / 100000.0d);
                continue;
            }
            try {
                CTCAndroidInput.receiveData(type, a, b, c, d);
            } catch (Throwable t) {
                System.err.println("[9lite-android] input dispatch failed: " + t);
                t.printStackTrace();
            }
        }
    }
}
