package net.ninelite.android;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.Component;
import java.awt.Frame;
import java.awt.KeyboardFocusManager;
import java.awt.Window;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import javax.swing.SwingUtilities;

/**
 * Loopback control port from the Android UI to the embedded Swing client.
 * One JSON request per line, one JSON response per line:
 *   {"cmd":"openSidebar","title":"Plugins"}
 */
final class ControlServer extends Thread {
    private static final Gson GSON = new Gson();

    private final int port;
    private ServerSocket server;

    ControlServer(int port) {
        super("lite-control");
        this.port = port;
    }

    @Override
    public void run() {
        try {
            server = new ServerSocket(port, 2, InetAddress.getByName("127.0.0.1"));
            while (!isInterrupted()) {
                try (Socket socket = server.accept()) {
                    socket.setTcpNoDelay(true);
                    BufferedReader in = new BufferedReader(
                        new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                    BufferedWriter out = new BufferedWriter(
                        new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
                    String line;
                    while ((line = in.readLine()) != null) {
                        if (line.trim().isEmpty()) {
                            continue;
                        }
                        JsonObject response = handle(line);
                        out.write(GSON.toJson(response));
                        out.write('\n');
                        out.flush();
                    }
                } catch (Exception ex) {
                    System.err.println("[9lite-android] control error: " + ex);
                }
            }
        } catch (Exception ex) {
            System.err.println("[9lite-android] control server stopped: " + ex);
        }
    }

    private static JsonObject handle(String line) {
        JsonObject response = new JsonObject();
        try {
            JsonElement parsed = JsonParser.parseString(line);
            if (!parsed.isJsonObject()) {
                return error(response, "bad request");
            }
            JsonObject request = parsed.getAsJsonObject();
            String cmd = string(request, "cmd");
            if ("openSidebar".equals(cmd)) {
                String problem = SidebarTabOpener.open(string(request, "title"));
                if (problem != null) {
                    return error(response, problem);
                }
                response.addProperty("ok", true);
            } else if ("focusGame".equals(cmd)) {
                // The native menu's Enter must reach the game canvas, not the Swing
                // button that opened the menu.
                SwingUtilities.invokeAndWait(() -> {
                    KeyboardFocusManager.getCurrentKeyboardFocusManager().clearGlobalFocusOwner();
                    for (Window window : Window.getWindows()) {
                        if (!window.isShowing() || !(window instanceof Frame)) {
                            continue;
                        }
                        Component canvas = InputFocus.findCanvas(window);
                        if (canvas != null) {
                            canvas.requestFocus();
                            break;
                        }
                    }
                });
                response.addProperty("ok", true);
            } else {
                return error(response, "unknown command");
            }
        } catch (Exception ex) {
            return error(response, String.valueOf(ex.getMessage()));
        }
        return response;
    }

    private static JsonObject error(JsonObject response, String message) {
        response.addProperty("ok", false);
        response.addProperty("error", message == null ? "error" : message);
        return response;
    }

    private static String string(JsonObject object, String name) {
        return object.has(name) && !object.get(name).isJsonNull()
            ? object.get(name).getAsString() : null;
    }
}
