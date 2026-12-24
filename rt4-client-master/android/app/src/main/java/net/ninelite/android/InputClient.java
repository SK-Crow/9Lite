package net.ninelite.android;

import android.util.Log;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Sends touch/mouse/key events to the shim's loopback input server as 5 big-endian ints matching
 * the embedded JVM's DataInputStream (CTCAndroidInput.receiveData arguments).
 *
 * Events are queued from the Android UI thread and written by a dedicated sender thread, so the
 * UI thread never touches the network.
 */
final class InputClient implements FrameView.InputSink {
    private static final String TAG = "9LiteInput";
    static final int PORT = 39311;
    static final int CONTROL_PORT = 39313;
    static final int LEFT = 1024;
    static final int MIDDLE = 2048;
    static final int RIGHT = 4096;

    private final BlockingQueue<int[]> queue = new LinkedBlockingQueue<>();
    private volatile boolean running = true;

    void start() {
        Thread thread = new Thread(this::loop, "input-sender");
        thread.setDaemon(true);
        thread.start();
    }

    void stop() {
        running = false;
        Thread thread = new Thread(() -> {
            // Wake the sender if it is blocked; closing happens in loop().
            queue.offer(new int[] {0, 0, 0, 0, 0});
        }, "input-stop");
        thread.setDaemon(true);
        thread.start();
    }

    private void loop() {
        DataOutputStream out = null;
        Socket socket = null;
        while (running) {
            int[] ev;
            try {
                ev = out == null ? queue.poll(100, TimeUnit.MILLISECONDS)
                    : queue.poll(100, TimeUnit.MILLISECONDS);
            } catch (InterruptedException e) {
                break;
            }
            if (!running) {
                break;
            }
            if (out == null) {
                try {
                    socket = new Socket();
                    socket.connect(new InetSocketAddress("127.0.0.1", PORT), 500);
                    socket.setTcpNoDelay(true);
                    out = new DataOutputStream(socket.getOutputStream());
                    Log.i(TAG, "connected to input server");
                } catch (IOException e) {
                    close(socket, out);
                    socket = null;
                    out = null;
                    if (ev != null && ev[0] != 0) {
                        queue.offer(ev);
                    }
                    try {
                        Thread.sleep(200);
                    } catch (InterruptedException ie) {
                        break;
                    }
                    continue;
                }
            }
            if (ev == null) {
                continue;
            }
            if (ev[0] == 0) {
                break;
            }
            try {
                out.writeInt(ev[0]);
                out.writeInt(ev[1]);
                out.writeInt(ev[2]);
                out.writeInt(ev[3]);
                out.writeInt(ev[4]);
                out.flush();
            } catch (IOException e) {
                Log.w(TAG, "input write failed, reconnecting", e);
                close(socket, out);
                socket = null;
                out = null;
            }
        }
        close(socket, out);
    }

    private static void close(Socket socket, DataOutputStream out) {
        if (out != null) {
            try {
                out.close();
            } catch (IOException ignored) {
            }
        }
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }

    private void send(int type, int a, int b, int c, int d) {
        if (!running) {
            return;
        }
        queue.offer(new int[] {type, a, b, c, d});
    }

    @Override
    public void move(int x, int y) {
        send(1003, x, y, 0, 0);
    }

    @Override
    public void button(int mask, boolean down) {
        send(1006, mask, down ? 1 : 0, 0, 0);
    }

    void charTyped(char c) {
        send(1000, c, 0, 0, 0);
    }

    void key(char ch, int awtKeyCode, boolean down) {
        send(1005, ch, awtKeyCode, down ? 1 : 0, 0);
    }

    @Override
    public void scroll(int notches) {
        if (notches != 0) {
            send(1007, notches, 0, 0, 0);
        }
    }

    @Override
    public void zoom(double factor) {
        if (factor > 0.0d && !Double.isNaN(factor) && !Double.isInfinite(factor)) {
            int fixed = (int) Math.round(factor * 100000.0d);
            if (fixed > 0) {
                send(1100, fixed, 0, 0, 0);
            }
        }
    }
}
