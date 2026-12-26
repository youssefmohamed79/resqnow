package com.example.emergencyapp;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;


// Shared by Police, Fire Department and Hospital.
public class ServiceActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_service);

        // Read the note that MainActivity attached.
        String type = getIntent().getStringExtra("type");
        if (type == null) type = "police";

        // Egypt numbers - change them if you need other ones.
        final String number;
        String title;
        String icon;
        final String situation;

        switch (type) {
            case "fire":
                number = "180"; title = "Fire Department"; icon = "🚒";
                situation = "There is a fire.";
                break;
            case "hospital":
                number = "123"; title = "Hospital / Ambulance"; icon = "🏥";
                situation = "I need medical help.";
                break;
            default:
                number = "122"; title = "Police"; icon = "🚓";
                situation = "I need the police.";
                break;
        }

        ((TextView) findViewById(R.id.tvIcon)).setText(icon);
        ((TextView) findViewById(R.id.tvTitle)).setText(title);
        ((TextView) findViewById(R.id.tvNumber)).setText("Number: " + number);

        // Implicit intent #1: "somebody who can dial, please dial this number".
        findViewById(R.id.btnDial).setOnClickListener(v -> {
            Intent dial = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + number));
            startSafely(dial);
        });

        // Implicit intent #2: "somebody who can send SMS, please open a message to this number".
        findViewById(R.id.btnSms).setOnClickListener(v -> {
            Intent sms = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + number));
            sms.putExtra("sms_body", Profile.buildHelpMessage(this, situation));
            startSafely(sms);
        });
    }

    private void startSafely(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No app found to do this", Toast.LENGTH_SHORT).show();
        }
    }
}
