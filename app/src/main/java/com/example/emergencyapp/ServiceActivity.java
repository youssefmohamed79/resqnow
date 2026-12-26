package com.example.emergencyapp;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;


// Shared by Police, Fire Department and Hospital.
public class ServiceActivity extends BaseActivity {

    private String situation;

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
        int icon;
        final String situation;

        switch (type) {
            case "fire":
                number = "180"; title = "Fire Department"; icon = R.drawable.ic_fire;
                situation = "There is a fire.";
                break;
            case "hospital":
                number = "123"; title = "Hospital / Ambulance"; icon = R.drawable.ic_hospital;
                situation = "I need medical help.";
                break;
            default:
                number = "122"; title = "Police"; icon = R.drawable.ic_police;
                situation = "I need the police.";
                break;
        }

        ((ImageView) findViewById(R.id.ivIcon)).setImageResource(icon);
        ((TextView) findViewById(R.id.tvTitle)).setText(title);
        ((TextView) findViewById(R.id.tvNumber)).setText(number);
        this.situation = situation;
        LocationHelper.warmUp(this);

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

    // onResume so the preview picks up a location that arrived after the screen opened.
    @Override
    protected void onResume() {
        super.onResume();
        ((TextView) findViewById(R.id.tvPreview)).setText(Profile.buildHelpMessage(this, situation));
    }
}
