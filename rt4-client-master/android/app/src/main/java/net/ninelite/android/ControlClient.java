package net.ninelite.android;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import org.json.JSONException;
import org.json.JSONObject;

/** One JSON request/response exchange with the shim's loopback control server. */
final class ControlClient {
    private ControlClient() {
    }

    static JSONObject call(JSONObject request) throws IOException {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", InputClient.CONTROL_PORT), 3000);
            socket.setSoTimeout(8000);
            socket.setTcpNoDelay(true);
            BufferedWriter out = new BufferedWriter(
                new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
            out.write(request.toString());
            out.write('\n');
            out.flush();
            BufferedReader in = new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            String line = in.readLine();
            if (line == null) {
                throw new IOException("no response from client");
            }
            JSONObject response = new JSONObject(line);
            if (!response.optBoolean("ok", false)) {
                throw new IOException(response.optString("error", "request failed"));
            }
            return response;
        } catch (JSONException ex) {
            throw new IOException("bad response: " + ex.getMessage());
        }
    }
}
