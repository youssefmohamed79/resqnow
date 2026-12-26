package com.example.emergencyapp;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/** DEBUG ONLY: a localhost TCP server that stands in for Bluetooth. */
class MockReceiver {

    interface Listener {   // called on the MAIN thread
        void onStatus(String status, boolean connected);
        void onReading(HeartRateReading reading);
    }

    static final int PORT = 8765;
    private static final String TAG = "ResQNow-Mock";
    private static final int MAX_LINE_BYTES = 1024;

    private final Listener listener;
    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile Session session;

    MockReceiver(Listener listener) {
        this.listener = listener;
    }

    boolean isRunning() {
        return session != null;
    }

    void start() {
        stop();
        session = new Session();
        session.start();
    }

    void stop() {
        Session old = session;
        session = null;
        if (old != null) old.shutdown();
    }

    private class Session extends Thread {
        private volatile boolean running = true;
        private volatile ServerSocket server;
        private volatile Socket client;

        @Override
        public void run() {
            try {
                server = new ServerSocket();
                server.setReuseAddress(true);
                server.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), PORT));
                while (running) {
                    status("Waiting on 127.0.0.1:" + PORT, false);
                    client = server.accept();       // one client at a time
                    if (!running) break;
                    Log.i(TAG, "accept() OK from " + client.getRemoteSocketAddress());
                    status("Mock simulator connected", true);
                    try {
                        readLines(client.getInputStream());
                    } catch (IOException e) {
                        Log.w(TAG, "Client IOException: " + e);
                    } finally {
                        Log.i(TAG, "Client connection closed");
                        close(client);
                    }
                }
            } catch (IOException e) {
                if (running) {
                    Log.w(TAG, "Server IOException: " + e);
                    status("Mock error: " + e, false);
                }
            } finally {
                close(client);
                close(server);
            }
        }

        // Same rule as Bluetooth: collect bytes until '\n', then parse the line.
        private void readLines(InputStream in) throws IOException {
            byte[] buffer = new byte[256];
            ByteArrayOutputStream line = new ByteArrayOutputStream();
            boolean tooLong = false;
            int count;
            while (running && (count = in.read(buffer)) != -1) {
                Log.i(TAG, "Received " + count + " bytes");
                for (int i = 0; i < count; i++) {
                    if (buffer[i] == '\n') {
                        if (!tooLong) handle(new String(line.toByteArray(), StandardCharsets.UTF_8));
                        line.reset();
                        tooLong = false;
                    } else if (line.size() < MAX_LINE_BYTES) {
                        line.write(buffer[i]);
                    } else {
                        tooLong = true;
                    }
                }
            }
        }

        private void handle(String text) {
            HeartRateReading reading = HeartRateParser.parse(text, "DEBUG mock"); // same parser
            if (reading == null) {
                Log.w(TAG, "Ignored invalid message");
                return;
            }
            post(() -> listener.onReading(reading));
        }

        private void status(String text, boolean connected) {
            Log.i(TAG, text);
            post(() -> listener.onStatus(text, connected));
        }

        private void post(Runnable action) {
            main.post(() -> {
                if (running) action.run();
            });
        }

        void shutdown() {
            running = false;
            close(client);
            close(server);
        }
    }

    private static void close(Closeable c) {
        if (c == null) return;
        try {
            c.close();
        } catch (IOException ignored) {
        }
    }
}
