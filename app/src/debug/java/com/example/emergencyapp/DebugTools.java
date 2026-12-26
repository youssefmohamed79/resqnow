package com.example.emergencyapp;

import android.app.Activity;
import android.graphics.Color;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

/** DEBUG version: adds the mock panel. The release folder has an empty version. */
final class DebugTools {

    private DebugTools() {
    }

    /** Returns the action that stops the mock (call it in onDestroy). */
    static Runnable attach(Activity activity, ViewGroup container, MockHost host) {
        TextView title = new TextView(activity);
        title.setText("DEBUG ONLY — mock receiver");
        title.setTextColor(Color.YELLOW);

        TextView status = new TextView(activity);
        status.setText("Mock: stopped");
        status.setTextColor(Color.WHITE);

        Button toggle = new Button(activity);
        toggle.setText("Start Mock Receiver");

        MockReceiver receiver = new MockReceiver(new MockReceiver.Listener() {
            @Override
            public void onStatus(String text, boolean connected) {
                status.setText("Mock: " + text);
                host.onMockConnection(connected);
            }

            @Override
            public void onReading(HeartRateReading reading) {
                host.onReading(reading);
            }
        });

        toggle.setOnClickListener(v -> {
            if (receiver.isRunning()) {
                receiver.stop();
                status.setText("Mock: stopped");
                toggle.setText("Start Mock Receiver");
                host.onMockConnection(false);
            } else {
                receiver.start();
                toggle.setText("Stop Mock Receiver");
            }
        });

        container.addView(title);
        container.addView(toggle);
        container.addView(status);
        return receiver::stop;
    }
}
