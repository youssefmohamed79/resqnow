package com.example.emergencyapp;

import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.core.content.IntentCompat;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

@SuppressLint("MissingPermission")   // permissions are checked in checkPermission()
@SuppressWarnings("deprecation")     // getDefaultAdapter() and disable()
public class BluetoothActivity extends BaseActivity {

    BluetoothAdapter bluetoothAdapter;
    ArrayList<String> devicesList = new ArrayList<>();
    private final Set<String> addresses = new HashSet<>();
    ArrayAdapter<String> adapter;
    private TextView tvBtState;
    private ActivityResultLauncher<String[]> permissionLauncher;
    private Runnable afterPermission;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bluetooth);

        tvBtState = findViewById(R.id.tvBtState);
        ListView list = findViewById(R.id.listViewDevices);
        list.setEmptyView(findViewById(R.id.tvEmpty));
        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        adapter = new ArrayAdapter<>(this, R.layout.item_device, devicesList);
        list.setAdapter(adapter);

        // Continue what the user asked for once the permission is granted.
        permissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                    Runnable next = afterPermission;
                    afterPermission = null;
                    if (next != null && !result.containsValue(false)) next.run();
                    else say("Bluetooth permission is needed for this");
                });

        findViewById(R.id.btnOn).setOnClickListener(v -> turnOnBluetooth());
        findViewById(R.id.btnOff).setOnClickListener(v -> turnOffBluetooth());
        findViewById(R.id.btnList).setOnClickListener(v -> showPairedDevices());
        findViewById(R.id.btnScan).setOnClickListener(v -> scanDevices());

        // Bluetooth broadcasts come from the Bluetooth app, not the system UID, so the receiver is exported.
        IntentFilter filter = new IntentFilter(BluetoothDevice.ACTION_FOUND);
        filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
        ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_EXPORTED);
    }

    private void turnOnBluetooth() {
        if (!isSupported() || !checkPermission(this::turnOnBluetooth)) return;
        if (!bluetoothAdapter.isEnabled()) {
            startSafely(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE));
        } else {
            say("Bluetooth is already on");
        }
    }

    private void turnOffBluetooth() {
        if (!isSupported() || !checkPermission(this::turnOffBluetooth)) return;
        // Works because targetSdk = 32 in build.gradle
        say(bluetoothAdapter.disable() ? "Bluetooth turned off"
                : "Turn Bluetooth off from the phone settings");
    }

    private void showPairedDevices() {
        if (!isReady(this::showPairedDevices)) return;
        if (bluetoothAdapter.isDiscovering()) bluetoothAdapter.cancelDiscovery();
        clearDevices();
        for (BluetoothDevice device : bluetoothAdapter.getBondedDevices()) add(device);
        tvBtState.setText(devicesList.isEmpty() ? "No paired devices" : "Paired devices");
    }

    private void scanDevices() {
        if (!isReady(this::scanDevices)) return;
        if (bluetoothAdapter.isDiscovering()) bluetoothAdapter.cancelDiscovery();
        clearDevices();
        tvBtState.setText(bluetoothAdapter.startDiscovery() ? "Scanning for devices…"
                : "Could not start scanning. Check that Location is on.");
    }

    private void clearDevices() {
        devicesList.clear();
        addresses.clear();
        adapter.notifyDataSetChanged();
    }

    private void add(BluetoothDevice device) {
        if (!addresses.add(device.getAddress())) return;
        String name = device.getName();
        devicesList.add(name == null ? device.getAddress() : name); // some devices have no name
        adapter.notifyDataSetChanged();
    }

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(intent.getAction())) {
                tvBtState.setText(devicesList.isEmpty() ? "Scan finished. No devices found."
                        : "Scan finished");
                return;
            }
            BluetoothDevice device = IntentCompat.getParcelableExtra(
                    intent, BluetoothDevice.EXTRA_DEVICE, BluetoothDevice.class);
            if (device != null) add(device);
        }
    };

    // Returns true if allowed; otherwise asks the user and runs "then" after they allow it.
    private boolean checkPermission(Runnable then) {
        String[] perms = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                ? new String[]{Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN}
                : new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION};
        for (String p : perms) {
            if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) {
                afterPermission = then;
                permissionLauncher.launch(perms);
                return false;
            }
        }
        return true;
    }

    private boolean isSupported() {
        if (bluetoothAdapter == null) say("This phone has no Bluetooth");
        return bluetoothAdapter != null;
    }

    // Paired and Scan need: Bluetooth exists, permission given, Bluetooth ON.
    private boolean isReady(Runnable then) {
        if (!isSupported() || !checkPermission(then)) return false;
        if (!bluetoothAdapter.isEnabled()) {
            say("Turn Bluetooth on first");
            return false;
        }
        return true;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        unregisterReceiver(receiver);
        try {
            if (bluetoothAdapter != null) bluetoothAdapter.cancelDiscovery();
        } catch (SecurityException ignored) {
        }
    }
}
