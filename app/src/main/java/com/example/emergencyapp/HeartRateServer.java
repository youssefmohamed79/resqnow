package com.example.emergencyapp;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothServerSocket;
import android.bluetooth.BluetoothSocket;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** Bluetooth Classic RFCOMM SERVER. The simulator is the client that connects to us. */
@SuppressLint("MissingPermission") // HeartRateActivity checks permissions before start()
public class HeartRateServer {

    public interface Listener {   // every method is called on the MAIN thread
        void onWaiting();
        void onConnected(String deviceName);
        void onReading(HeartRateReading reading);
        void onDisconnected();
        void onError(String message);
    }

    private static final String TAG = "ResQNow-BT";
    private static final String SERVICE_NAME = "ResQNow Heart Rate";
    private static final UUID SERVICE_UUID =
            UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    private static final int MAX_LINE_BYTES = 1024;

    private final BluetoothAdapter adapter;
    private final Listener listener;
    private final Handler main = new Handler(Looper.getMainLooper());
    private Session session;

    public HeartRateServer(BluetoothAdapter adapter, Listener listener) {
        this.adapter = adapter;
        this.listener = listener;
    }

    public void start() {
        stop();
        session = new Session();
        session.start();
    }

    public void stop() {
        if (session != null) {
            session.shutdown();
            session = null;
        }
    }

    /** One background thread: wait -> connect -> read -> wait again. */
    private class Session extends Thread {
        private volatile boolean running = true;
        private volatile BluetoothServerSocket serverSocket;
        private volatile BluetoothSocket client;

        @Override
        public void run() {
            while (running) {
                boolean connected = false;
                try {
                    serverSocket = adapter.listenUsingRfcommWithServiceRecord(SERVICE_NAME, SERVICE_UUID);
                    if (!running) break;
                    Log.i(TAG, "Listening");
                    post(listener::onWaiting);

                    client = serverSocket.accept();   // blocks here until the simulator connects
                    close(serverSocket);              // one client at a time
                    if (!running) break;

                    connected = true;
                    String name = nameOf(client.getRemoteDevice());
                    Log.i(TAG, "Connected: " + name);
                    post(() -> listener.onConnected(name));

                    readLines(client.getInputStream(), name);
                } catch (IOException e) {
                    Log.w(TAG, "Bluetooth I/O: " + e.getMessage());
                    if (!connected) {                 // could not listen at all
                        post(() -> listener.onError("Cannot listen. Is Bluetooth ON?"));
                        break;
                    }
                } catch (SecurityException e) {
                    Log.e(TAG, "Permission missing", e);
                    post(() -> listener.onError("Bluetooth permission missing"));
                    break;
                } finally {
                    close(client);
                    close(serverSocket);
                }
                if (connected && running) {
                    Log.i(TAG, "Disconnected, listening again");
                    post(listener::onDisconnected);
                }
            }
        }

        // Collects bytes until '\n'. A message split over several reads is handled naturally.
        private void readLines(InputStream in, String source) throws IOException {
            byte[] buffer = new byte[256];
            ByteArrayOutputStream line = new ByteArrayOutputStream();
            boolean tooLong = false;
            int count;
            while (running && (count = in.read(buffer)) != -1) {
                for (int i = 0; i < count; i++) {
                    if (buffer[i] == '\n') {
                        if (!tooLong) handle(new String(line.toByteArray(), StandardCharsets.UTF_8), source);
                        line.reset();
                        tooLong = false;
                    } else if (line.size() < MAX_LINE_BYTES) {
                        line.write(buffer[i]);
                    } else {
                        tooLong = true;               // ignore garbage until the next newline
                    }
                }
            }
        }

        private void handle(String text, String source) {
            HeartRateReading reading = HeartRateParser.parse(text, source);
            if (reading == null) {
                Log.w(TAG, "Ignored invalid message");
                return;
            }
            post(() -> listener.onReading(reading));
        }

        private void post(Runnable action) {
            main.post(() -> {
                if (running) action.run();            // nothing arrives after stop()
            });
        }

        void shutdown() {
            running = false;
            close(serverSocket);   // makes accept() return
            close(client);         // makes read() return
        }
    }

    private static String nameOf(BluetoothDevice device) {
        String name = device.getName();
        return name != null ? name : device.getAddress();
    }

    // Closing the socket also closes its streams.
    private static void close(Closeable c) {
        if (c == null) return;
        try {
            c.close();
        } catch (IOException e) {
            Log.w(TAG, "Close failed", e);
        }
    }
}
