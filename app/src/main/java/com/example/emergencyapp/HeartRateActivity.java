package com.example.emergencyapp;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class HeartRateActivity extends BaseActivity implements HeartRateServer.Listener, MockHost {

    private TextView tvBpm, tvCategory, tvTime, tvStatus, tvDevice, tvCount, btnListen;
    private BluetoothAdapter adapter;
    private HeartRateServer server;
    private HeartRateRepository repository;
    private final HeartRateAdapter listAdapter = new HeartRateAdapter();

    private boolean wantListening = true;  // start automatically when the screen opens
    private boolean listening = false;
    private boolean connected = false;
    private boolean mockConnected = false;
    private Runnable stopMock;
    private boolean askedPermission = false;

    // Automatic SOS: fire once per abnormal episode, at most once per minute.
    private static final long SOS_COOLDOWN_MS = 60_000;
    private boolean sosArmed = true;
    private long lastSosTime = -SOS_COOLDOWN_MS;
    private long lastLocationTime;
    private TextView tvSos;

    private ActivityResultLauncher<String[]> permissionLauncher;
    private ActivityResultLauncher<Intent> enableLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_heart_rate);

        tvBpm = findViewById(R.id.tvBpm);
        tvCategory = findViewById(R.id.tvCategory);
        tvTime = findViewById(R.id.tvTime);
        tvStatus = findViewById(R.id.tvBtStatus);
        tvDevice = findViewById(R.id.tvDevice);
        tvCount = findViewById(R.id.tvCount);
        tvSos = findViewById(R.id.tvSos);
        btnListen = findViewById(R.id.btnHeartListen);

        RecyclerView list = findViewById(R.id.rvReadings);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(listAdapter);

        BluetoothManager manager = (BluetoothManager) getSystemService(BLUETOOTH_SERVICE);
        adapter = (manager == null) ? null : manager.getAdapter();
        server = new HeartRateServer(adapter, this);
        repository = new HeartRateRepository(this);
        repository.deleteOlderThanDays(7);
        LocationHelper.warmUp(this);

        permissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                    if (hasPermissions()) startListening(false);
                    else showStopped("Bluetooth permission denied");
                });
        enableLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), result -> {
                    if (result.getResultCode() == RESULT_OK) startListening(false);
                    else showStopped("Bluetooth is off");
                });

        // Does nothing in release builds.
        stopMock = DebugTools.attach(this, findViewById(R.id.debugContainer), this);

        btnListen.setOnClickListener(v -> {
            if (listening) {
                wantListening = false;
                server.stop();
                showStopped("Stopped");
            } else {
                wantListening = true;
                startListening(true);
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        refreshHistory();
        if (wantListening && !listening) startListening(false);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Not in onStop: the SOS phone call covers this screen and must not cut the connection.
        server.stop();
        stopMock.run();
    }

    private void startListening(boolean fromButton) {
        if (adapter == null) {
            showStopped("Bluetooth is not available on this device");
            return;
        }
        if (!hasPermissions()) {
            showStopped("Bluetooth permission needed");
            if (fromButton || !askedPermission) {
                askedPermission = true;
                permissionLauncher.launch(new String[]{Manifest.permission.BLUETOOTH_CONNECT,
                        Manifest.permission.BLUETOOTH_SCAN});
            }
            return;
        }
        if (!adapter.isEnabled()) {
            showStopped("Bluetooth is off");
            if (fromButton) enableLauncher.launch(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE));
            return;
        }
        listening = true;
        btnListen.setText("Stop listening");
        tvStatus.setText("Starting server...");
        server.start();
    }

    private boolean hasPermissions() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true; // Android 11 and older
        return ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT)
                == PackageManager.PERMISSION_GRANTED
                && ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void showStopped(String message) {
        listening = false;
        connected = false;
        tvStatus.setText(message);
        tvDevice.setText("Device: none");
        btnListen.setText("Listen for heart rate");
    }

    private void refreshHistory() {
        repository.load((recent, latest, last24h) -> {
            listAdapter.setItems(recent);
            tvCount.setText("Readings in the last 24 hours: " + last24h);
            // Old data is only shown (and labelled) while nothing is connected.
            if (!connected && !mockConnected && latest != null) {
                show(latest, "Last saved: ");
            }
        });
    }

    private void show(HeartRateReading r, String prefix) {
        tvBpm.setText(r.bpm + " BPM");
        tvCategory.setText(HeartRateReading.category(r.bpm));
        tvTime.setText(prefix + r.formattedTime());
    }

    @Override
    public void onMockConnection(boolean isConnected) {
        mockConnected = isConnected;
        if (isConnected) {
            tvBpm.setText("-- BPM");
            tvCategory.setText("Waiting for data");
            tvTime.setText("");
        }
    }

    // ----- Server callbacks (main thread) -----
    @Override
    public void onWaiting() {
        tvStatus.setText("Waiting for the heart-rate device to connect");
    }

    @Override
    public void onConnected(String deviceName) {
        connected = true;
        tvStatus.setText("Connected");
        tvDevice.setText("Device: " + deviceName);
        tvBpm.setText("-- BPM");
        tvCategory.setText("Waiting for data");
        tvTime.setText("");
    }

    @Override
    public void onReading(HeartRateReading reading) {
        show(reading, "Last received: ");
        // Keep the position fresh, so an alert much later does not send where you were.
        if (SystemClock.elapsedRealtime() - lastLocationTime > 60_000) {
            lastLocationTime = SystemClock.elapsedRealtime();
            LocationHelper.warmUp(this);
        }
        repository.save(reading);
        refreshHistory();   // runs after the save (same single background thread)
        checkForSos(reading.bpm);
    }

    private void checkForSos(int bpm) {
        boolean abnormal = SosRules.isAbnormalHeartRate(bpm);
        if (!abnormal) {
            sosArmed = true;                 // back to normal -> ready for the next episode
            return;
        }
        long now = SystemClock.elapsedRealtime();
        if (!sosArmed || now - lastSosTime < SOS_COOLDOWN_MS) return;
        sosArmed = false;
        lastSosTime = now;
        String reason = "Automatic alert: heart rate is " + bpm + " BPM.";
        tvSos.setText("Heart rate " + bpm + " BPM. Sending SOS…");
        SosHelper.sendSms(this, reason, (ok, message) -> tvSos.setText(message + " (" + bpm + " BPM)"));
        String phone = Profile.get(this, "contactPhone");
        if (!phone.isEmpty() && !SosHelper.call(this, phone)) say("The call could not start");
    }

    @Override
    public void onDisconnected() {
        connected = false;
        tvStatus.setText("Disconnected. Waiting to reconnect");
        tvDevice.setText("Device: none");
        tvTime.setText("Connection lost. The value above is old.");
    }

    @Override
    public void onError(String message) {
        server.stop();
        showStopped(message);
    }
}
