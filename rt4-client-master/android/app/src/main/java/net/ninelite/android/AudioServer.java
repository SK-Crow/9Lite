package net.ninelite.android;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.util.Log;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;

/**
 * Plays PCM audio streamed by the embedded JVM's AndroidAudioChannel over loopback.
 * The Android app owns the audio output (AudioTrack); the JVM owns sound synthesis
 * and mixing. One stream per game channel (music and sound effects).
 */
final class AudioServer {
    private static final String TAG = "9LiteAudio";
    static final int PORT = 39312;
    private static final int MAGIC = 0x394C4155; // "9LAU"

    private volatile boolean running = true;

    void start() {
        Thread thread = new Thread(this::loop, "audio-server");
        thread.setDaemon(true);
        thread.start();
    }

    void stop() {
        running = false;
    }

    private void loop() {
        try (ServerSocket server = new ServerSocket()) {
            server.setReuseAddress(true);
            server.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), PORT));
            Log.i(TAG, "audio server on 127.0.0.1:" + PORT);
            while (running) {
                Socket socket = server.accept();
                socket.setTcpNoDelay(true);
                Thread stream = new Thread(() -> handle(socket), "audio-stream");
                stream.setDaemon(true);
                stream.start();
            }
        } catch (Throwable t) {
            Log.e(TAG, "audio server stopped", t);
        }
    }

    private void handle(Socket socket) {
        AudioTrack track = null;
        try (Socket s = socket) {
            DataInputStream in = new DataInputStream(s.getInputStream());
            int magic = in.readInt();
            int sampleRate = in.readInt();
            int channels = in.readInt();
            if (magic != MAGIC || (channels != 1 && channels != 2)
                    || sampleRate < 8000 || sampleRate > 192000) {
                Log.w(TAG, "bad audio header: magic=" + Integer.toHexString(magic)
                        + " rate=" + sampleRate + " channels=" + channels);
                return;
            }
            int channelMask = channels == 2
                    ? AudioFormat.CHANNEL_OUT_STEREO : AudioFormat.CHANNEL_OUT_MONO;
            int minBuffer = AudioTrack.getMinBufferSize(sampleRate, channelMask,
                    AudioFormat.ENCODING_PCM_16BIT);
            if (minBuffer <= 0) {
                Log.w(TAG, "unsupported audio format: " + sampleRate + " Hz, " + channels + " ch");
                return;
            }
            int bufferBytes = Math.max(minBuffer * 2, 1024);
            AudioFormat format = new AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(channelMask)
                    .build();
            AudioAttributes attributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build();
            track = new AudioTrack.Builder()
                    .setAudioAttributes(attributes)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build();
            if (track.getState() != AudioTrack.STATE_INITIALIZED) {
                Log.e(TAG, "AudioTrack init failed, state=" + track.getState());
                track.release();
                track = null;
                return;
            }
            track.play();
            Log.i(TAG, "audio stream opened: " + sampleRate + " Hz, " + channels
                    + " ch, buffer=" + bufferBytes);
            byte[] buf = new byte[256 * channels * 2];
            long total = 0;
            while (running) {
                try {
                    in.readFully(buf);
                } catch (EOFException eof) {
                    break;
                }
                int written = track.write(buf, 0, buf.length, AudioTrack.WRITE_BLOCKING);
                if (written < 0) {
                    Log.w(TAG, "AudioTrack.write failed: " + written);
                    break;
                }
                total += written;
            }
            Log.i(TAG, "audio stream closed after " + total + " bytes");
        } catch (Throwable t) {
            if (running) {
                Log.w(TAG, "audio stream ended: " + t);
            }
        } finally {
            if (track != null) {
                try {
                    track.stop();
                } catch (Throwable ignored) {
                }
                track.release();
            }
        }
    }
}
