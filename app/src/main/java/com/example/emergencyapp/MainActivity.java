package com.example.emergencyapp;

import android.Manifest;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.ScaleAnimation;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.navigation.NavigationView;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends BaseActivity {

    // ----- Accelerometer (your part) -----
    private SensorManager sensorManager;
    private Sensor accelerometer;
    private SensorEventListener acclEventListener;
    private boolean isLandscape = false;   // remembers the current mode

    private boolean askedPermissions = false;
    private DrawerLayout drawer;
    private TextView tvDrawerName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // ----- Accelerometer setup -----
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        acclEventListener = new SensorEventListener() {
            @Override
            public void onAccuracyChanged(Sensor sensor, int accuracy) {}

            @Override
            public void onSensorChanged(SensorEvent sensorEvent) {
                // values[0] = x axis (left/right), values[1] = y axis (up/down)
                float tilt = Math.abs(sensorEvent.values[0]) - Math.abs(sensorEvent.values[1]);
                // A phone lying flat gives two near-zero values; ignore that noise.
                if (Math.abs(tilt) < 4) return;
                boolean landscapeNow = tilt > 0;

                // Only act when the mode really changed (this event fires many times per second).
                if (landscapeNow != isLandscape) {
                    isLandscape = landscapeNow;
                    if (landscapeNow) {
                        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
                    } else {
                        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
                    }
                }
            }
        };

        drawer = findViewById(R.id.drawerLayout);

        // First launch: no Medical Report yet -> go to the setup screen.
        if (savedInstanceState != null) askedPermissions = savedInstanceState.getBoolean("asked");
        isLandscape = getResources().getConfiguration().orientation
                == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        if (!Profile.isSaved(this) && savedInstanceState == null) {
            startActivity(new Intent(this, SetupActivity.class));
        }

        // ----- Sidebar -----
        findViewById(R.id.btnMenu).setOnClickListener(v -> drawer.openDrawer(GravityCompat.START));

        NavigationView nav = findViewById(R.id.navView);
        tvDrawerName = nav.getHeaderView(0).findViewById(R.id.tvDrawerName);
        nav.setNavigationItemSelectedListener(item -> {
            drawer.closeDrawer(GravityCompat.START);
            int id = item.getItemId();
            if (id == R.id.menuPolice) openService("police");
            else if (id == R.id.menuFire) openService("fire");
            else if (id == R.id.menuHospital) openService("hospital");
            else if (id == R.id.menuCar) startActivity(new Intent(this, CarActivity.class));
            else if (id == R.id.menuHeart) startActivity(new Intent(this, HeartRateActivity.class));
            else if (id == R.id.menuBluetooth) startActivity(new Intent(this, BluetoothActivity.class));
            else startActivity(new Intent(this, SetupActivity.class));
            return true;
        });

        findViewById(R.id.cardReady).setOnClickListener(v -> fixReadiness());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawer.isDrawerOpen(GravityCompat.START)) {
                    drawer.closeDrawer(GravityCompat.START);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });

        // ----- Main buttons (explicit intents) -----
        findViewById(R.id.btnPolice).setOnClickListener(v -> openService("police"));
        findViewById(R.id.btnFire).setOnClickListener(v -> openService("fire"));
        findViewById(R.id.btnHospital).setOnClickListener(v -> openService("hospital"));
        findViewById(R.id.btnCar).setOnClickListener(v ->
                startActivity(new Intent(this, CarActivity.class)));
        findViewById(R.id.btnHeart).setOnClickListener(v ->
                startActivity(new Intent(this, HeartRateActivity.class)));
        findViewById(R.id.btnBluetooth).setOnClickListener(v ->
                startActivity(new Intent(this, BluetoothActivity.class)));

        View sos = findViewById(R.id.btnSos);
        sos.setOnClickListener(v -> startActivity(new Intent(this, SosActivity.class)));
        startPulse(sos);
    }

    @Override
    protected void onResume() {
        super.onResume();

        // Start listening to the accelerometer while the screen is visible.
        if (accelerometer != null) {
            sensorManager.registerListener(acclEventListener, accelerometer,
                    SensorManager.SENSOR_DELAY_NORMAL);
        }

        LocationHelper.warmUp(this);

        String name = Profile.get(this, "name");
        tvDrawerName.setText(name.isEmpty() ? "No name yet" : name);
        showReadiness();

        if (Profile.isSaved(this) && !askedPermissions) {
            askedPermissions = true;
            // Ask only for what is missing; approximate location already counts as granted.
            List<String> missing = new ArrayList<>();
            if (!LocationHelper.hasPermission(this)) {
                missing.add(Manifest.permission.ACCESS_FINE_LOCATION);
                missing.add(Manifest.permission.ACCESS_COARSE_LOCATION);
            }
            if (!granted(Manifest.permission.SEND_SMS)) missing.add(Manifest.permission.SEND_SMS);
            if (!granted(Manifest.permission.CALL_PHONE)) missing.add(Manifest.permission.CALL_PHONE);
            if (!missing.isEmpty()) {
                ActivityCompat.requestPermissions(this, missing.toArray(new String[0]), 1);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        LocationHelper.warmUp(this);
        showReadiness();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putBoolean("asked", askedPermissions);
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Stop listening when the screen is hidden -> saves battery.
        sensorManager.unregisterListener(acclEventListener);
    }

    // What would stop an SOS from working right now, or null when everything is ready.
    private String problem() {
        if (Profile.get(this, "contactPhone").isEmpty()) return "Add an SOS contact";
        if (!granted(Manifest.permission.SEND_SMS)) return "Allow SMS so SOS can be sent";
        if (!LocationHelper.hasPermission(this)) return "Allow location so help can find you";
        if (!LocationHelper.isOn(this)) return "Location is switched off";
        return null;
    }

    private boolean granted(String permission) {
        return ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED;
    }

    private void showReadiness() {
        String problem = problem();
        TextView ready = findViewById(R.id.tvReady);
        String location = LocationHelper.isPrecise(this) ? "location" : "approximate location";
        ready.setText(problem == null ? "SOS ready. Your contact, SMS and " + location + " are set."
                : problem + ". Tap to fix.");
        ready.setTextColor(ContextCompat.getColor(this, problem == null ? R.color.ok : R.color.warn));
    }

    private void fixReadiness() {
        // No contact, or everything fine: edit the report. Otherwise the app's permission settings.
        if (problem() == null || Profile.get(this, "contactPhone").isEmpty()) {
            startActivity(new Intent(this, SetupActivity.class));
        } else if (LocationHelper.hasPermission(this) && !LocationHelper.isOn(this)
                && granted(Manifest.permission.SEND_SMS)) {
            startSafely(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
        } else {
            startSafely(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", getPackageName(), null)));
        }
    }

    private void openService(String type) {
        Intent i = new Intent(this, ServiceActivity.class);
        i.putExtra("type", type);
        startActivity(i);
    }

    private void startPulse(View v) {
        ScaleAnimation pulse = new ScaleAnimation(
                1f, 1.06f, 1f, 1.06f,
                Animation.RELATIVE_TO_SELF, 0.5f,
                Animation.RELATIVE_TO_SELF, 0.5f);
        pulse.setDuration(900);
        pulse.setRepeatCount(Animation.INFINITE);
        pulse.setRepeatMode(Animation.REVERSE);
        v.startAnimation(pulse);
    }
}
