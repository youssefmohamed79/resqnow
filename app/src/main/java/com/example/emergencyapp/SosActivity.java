package com.example.emergencyapp;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.telephony.SmsManager;
import android.view.View;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import java.util.ArrayList;

public class SosActivity extends BaseActivity {

    private CountDownTimer timer;
    private TextView tvCountdown, tvStatus;
    private TextView btnCancel, btnCall;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sos);

        tvCountdown = findViewById(R.id.tvCountdown);
        tvStatus = findViewById(R.id.tvStatus);
        btnCancel = findViewById(R.id.btnCancel);
        btnCall = findViewById(R.id.btnCallAmbulance);

        btnCancel.setOnClickListener(v -> {
            timer.cancel();   // stop the countdown -> nothing is sent
            finish();
        });

        btnCall.setOnClickListener(v ->
                startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:123"))));

        // 5-second countdown, one tick per second.
        timer = new CountDownTimer(5000, 1000) {
            @Override
            public void onTick(long millisLeft) {
                tvCountdown.setText(String.valueOf(Math.round(millisLeft / 1000.0)));
            }

            @Override
            public void onFinish() {
                tvCountdown.setText("0");
                sendSos();
            }
        }.start();
    }

    private void sendSos() {
        btnCancel.setVisibility(View.GONE);
        btnCall.setVisibility(View.VISIBLE); // option to call emergency services

        String phone = Profile.get(this, "contactPhone");
        if (phone.isEmpty()) {
            tvStatus.setText("❌ No SOS contact saved. Edit your Medical Report first.");
            return;
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            tvStatus.setText("❌ SMS permission not granted. Allow it in the phone settings.");
            return;
        }

        try {
            String message = Profile.buildHelpMessage(this, "I pressed the SOS button.");
            SmsManager sms = android.os.Build.VERSION.SDK_INT >= 31
                    ? getSystemService(SmsManager.class) : SmsManager.getDefault();
            ArrayList<String> parts = sms.divideMessage(message); // long text -> several parts
            sms.sendMultipartTextMessage(phone, null, parts, null, null);
            tvStatus.setText("✅ SOS message sent to " + Profile.get(this, "contactName"));
        } catch (Exception e) {
            tvStatus.setText("❌ Sending failed. Please call for help.");
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timer != null) timer.cancel();
    }
}
