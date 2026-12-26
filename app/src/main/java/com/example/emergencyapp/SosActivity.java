package com.example.emergencyapp;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.SystemClock;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

public class SosActivity extends BaseActivity {

    private static final long COUNTDOWN_MS = 5000;

    private CountDownTimer timer;
    private TextView tvCountdown, tvStatus;
    private View btnCancel, btnCall, btnCallContact;
    private long deadline;
    private boolean sent;       // saved, so a recreated screen never sends a second SMS
    private String status = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sos);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        LocationHelper.warmUp(this);

        tvCountdown = findViewById(R.id.tvCountdown);
        tvStatus = findViewById(R.id.tvStatus);
        btnCancel = findViewById(R.id.btnCancel);
        btnCall = findViewById(R.id.btnCallAmbulance);
        btnCallContact = findViewById(R.id.btnCallContact);

        btnCancel.setOnClickListener(v -> {
            timer.cancel();   // stop the countdown -> nothing is sent
            finish();
        });
        btnCall.setOnClickListener(v ->
                startSafely(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:123"))));
        btnCallContact.setOnClickListener(v ->
                SosHelper.call(this, Profile.get(this, "contactPhone")));

        deadline = SystemClock.elapsedRealtime() + COUNTDOWN_MS;
        if (savedInstanceState != null) {
            deadline = savedInstanceState.getLong("deadline", deadline);
            sent = savedInstanceState.getBoolean("sent");
            status = savedInstanceState.getString("status", "");
        }
        if (sent) {
            showSentState();
            return;
        }

        // 5-second countdown, one tick per second.
        timer = new CountDownTimer(Math.max(0, deadline - SystemClock.elapsedRealtime()), 250) {
            @Override
            public void onTick(long millisLeft) {
                tvCountdown.setText(String.valueOf((millisLeft + 999) / 1000));
            }

            @Override
            public void onFinish() {
                sendSos();
            }
        }.start();
    }

    private void sendSos() {
        sent = true;
        status = "Sending your SOS message…";
        showSentState();
        SosHelper.sendSms(this, "I pressed the SOS button.", (ok, message) -> {
            status = message;
            tvStatus.setText(message);
        });
    }

    private void showSentState() {
        tvCountdown.setVisibility(View.GONE);
        tvStatus.setText(status);
        btnCancel.setVisibility(View.GONE);
        btnCall.setVisibility(View.VISIBLE); // option to call emergency services
        btnCallContact.setVisibility(Profile.get(this, "contactPhone").isEmpty() ? View.GONE : View.VISIBLE);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putLong("deadline", deadline);
        out.putBoolean("sent", sent);
        out.putString("status", status);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timer != null) timer.cancel();
    }
}
