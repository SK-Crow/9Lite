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
            if (type == 1100) {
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
