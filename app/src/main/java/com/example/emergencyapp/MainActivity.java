package com.example.emergencyapp;

import android.Manifest;
import android.content.Intent;
import android.content.pm.ActivityInfo;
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
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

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
                boolean landscapeNow = Math.abs(sensorEvent.values[0]) > Math.abs(sensorEvent.values[1]);

                // Only act when the mode really changed (this event fires many times per second).
                if (landscapeNow != isLandscape) {
                    isLandscape = landscapeNow;
                    if (landscapeNow) {
                        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
                    } else {
                        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
                    }
                }
            }
        };

        drawer = findViewById(R.id.drawerLayout);
        tvDrawerName = findViewById(R.id.tvDrawerName);

        // First launch: no Medical Report yet -> go to the setup screen.
        if (!Profile.isSaved(this)) {
            startActivity(new Intent(this, SetupActivity.class));
        }

        // ----- Sidebar -----
        findViewById(R.id.btnMenu).setOnClickListener(v -> drawer.openDrawer(GravityCompat.START));

        findViewById(R.id.menuEditMedical).setOnClickListener(v -> {
            drawer.closeDrawer(GravityCompat.START);
            startActivity(new Intent(this, SetupActivity.class));
        });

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

        String name = Profile.get(this, "name");
        tvDrawerName.setText(name.isEmpty() ? "No name yet" : name);

        if (Profile.isSaved(this) && !askedPermissions) {
            askedPermissions = true;
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.SEND_SMS,
                    Manifest.permission.CALL_PHONE}, 1);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Stop listening when the screen is hidden -> saves battery.
        sensorManager.unregisterListener(acclEventListener);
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
