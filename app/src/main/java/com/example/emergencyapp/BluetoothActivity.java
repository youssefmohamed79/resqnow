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
import android.widget.Toast;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.IntentCompat;

import java.util.ArrayList;
import java.util.Set;

@SuppressLint("MissingPermission")   // permissions are checked in checkPermission()
@SuppressWarnings("deprecation")     // getDefaultAdapter() and disable() are used like the lecture
public class BluetoothActivity extends BaseActivity {

    TextView btnOn, btnOff, btnList, btnScan;
    ListView listViewDevices;

    BluetoothAdapter bluetoothAdapter;
    ArrayList<String> devicesList = new ArrayList<>();
    ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bluetooth);

        btnOn = findViewById(R.id.btnOn);
        btnOff = findViewById(R.id.btnOff);
        btnList = findViewById(R.id.btnList);
        btnScan = findViewById(R.id.btnScan);
        listViewDevices = findViewById(R.id.listViewDevices);

        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();

        adapter = new ArrayAdapter<>(this, R.layout.item_device, devicesList);
        listViewDevices.setAdapter(adapter);

        btnOn.setOnClickListener(v -> turnOnBluetooth());
        btnOff.setOnClickListener(v -> turnOffBluetooth());
        btnList.setOnClickListener(v -> showPairedDevices());
        btnScan.setOnClickListener(v -> scanDevices());

        // Android announces every device it finds; this receiver catches the announcement.
        ContextCompat.registerReceiver(this, receiver,
                new IntentFilter(BluetoothDevice.ACTION_FOUND),
                ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    private void turnOnBluetooth() {
        if (bluetoothAdapter == null) {
            Toast.makeText(this, "Bluetooth not supported", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!checkPermission()) return;

        if (!bluetoothAdapter.isEnabled()) {
            Intent intent = new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE);
            startActivity(intent);
        } else {
            Toast.makeText(this, "Bluetooth is already ON", Toast.LENGTH_SHORT).show();
        }
    }

    private void turnOffBluetooth() {
        if (bluetoothAdapter == null) {
            Toast.makeText(this, "Bluetooth not supported", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!checkPermission()) return;

        // Works because targetSdk = 32 in build.gradle.kts
        bluetoothAdapter.disable();
        Toast.makeText(this, "Bluetooth OFF", Toast.LENGTH_SHORT).show();
    }

    private void showPairedDevices() {
        if (!isReady()) return;

        if (bluetoothAdapter.isDiscovering()) bluetoothAdapter.cancelDiscovery();

        Set<BluetoothDevice> pairedDevices = bluetoothAdapter.getBondedDevices();

        devicesList.clear();

        if (pairedDevices.size() > 0) {
            for (BluetoothDevice device : pairedDevices) {
                devicesList.add(device.getName());
            }
        } else {
            devicesList.add("No paired devices found");
        }

        adapter.notifyDataSetChanged();
    }

    private void scanDevices() {
        if (!isReady()) return;

        devicesList.clear();
        adapter.notifyDataSetChanged();

        if (bluetoothAdapter.isDiscovering()) bluetoothAdapter.cancelDiscovery();
        bluetoothAdapter.startDiscovery();
        Toast.makeText(this, "Scanning...", Toast.LENGTH_SHORT).show();
    }

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            BluetoothDevice device = IntentCompat.getParcelableExtra(
                    intent, BluetoothDevice.EXTRA_DEVICE, BluetoothDevice.class);
            if (device == null) return;

            String name = device.getName();
            if (name == null) name = device.getAddress(); // some devices have no name

            if (!devicesList.contains(name)) {
                devicesList.add(name);
                adapter.notifyDataSetChanged();
            }
        }
    };

    // Returns true if allowed; otherwise asks the user and returns false.
    private boolean checkPermission() {
        String[] perms;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            perms = new String[]{Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN};
        } else {
            perms = new String[]{Manifest.permission.ACCESS_FINE_LOCATION};
        }
        for (String p : perms) {
            if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, perms, 1);
                return false;
            }
        }
        return true;
    }

    // Paired and Scan need: Bluetooth exists, permission given, Bluetooth ON.
    private boolean isReady() {
        if (bluetoothAdapter == null) {
            Toast.makeText(this, "Bluetooth not supported", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (!checkPermission()) return false;
        if (!bluetoothAdapter.isEnabled()) {
            Toast.makeText(this, "Turn Bluetooth ON first", Toast.LENGTH_SHORT).show();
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
