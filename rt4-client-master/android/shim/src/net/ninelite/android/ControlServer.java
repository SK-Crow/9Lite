package net.ninelite.android;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import net.runelite.client.ui.LiteMobileBridge;

/**
 * Loopback control port for the native Android plugin list and settings screens.
 *
 * One JSON request per line, one JSON response per line. It only reads and
 * writes the real plugin manager and config store through LiteMobileBridge:
 *   {"cmd":"plugins"}
 *   {"cmd":"detail","id":"camera"}
 *   {"cmd":"set","group":"camera","key":"cameraSpeed","value":"2.5"}
 *   {"cmd":"reset","id":"graphics"}
 *   {"cmd":"enable","id":"camera","enabled":false}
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
            if (!LiteMobileBridge.isReady()) {
                return error(response, "client is not ready yet");
            }
            if ("plugins".equals(cmd)) {
                response.addProperty("ok", true);
                response.add("plugins", GSON.toJsonTree(LiteMobileBridge.listPlugins()));
            } else if ("detail".equals(cmd)) {
                LiteMobileBridge.PluginDetail detail =
                    LiteMobileBridge.getPlugin(string(request, "id"));
                if (detail == null) {
                    return error(response, "unknown plugin");
                }
                response.addProperty("ok", true);
                response.add("detail", GSON.toJsonTree(detail));
            } else if ("set".equals(cmd)) {
                String problem = LiteMobileBridge.setValue(
                    string(request, "group"), string(request, "key"), string(request, "value"));
                if (problem != null) {
                    return error(response, problem);
                }
                response.addProperty("ok", true);
                response.addProperty("value", LiteMobileBridge.readValue(
                    string(request, "group"), string(request, "key")));
            } else if ("reset".equals(cmd)) {
                String problem = LiteMobileBridge.resetPlugin(string(request, "id"));
                if (problem != null) {
                    return error(response, problem);
                }
                response.addProperty("ok", true);
            } else if ("enable".equals(cmd)) {
                boolean enabled = request.has("enabled") && request.get("enabled").getAsBoolean();
                String problem = LiteMobileBridge.setEnabled(string(request, "id"), enabled);
                if (problem != null) {
                    return error(response, problem);
                }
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
