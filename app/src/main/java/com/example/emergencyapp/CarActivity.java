package com.example.emergencyapp;

import android.content.ActivityNotFoundException;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;

public class CarActivity extends BaseActivity {

    private Uri photoUri;
    private ActivityResultLauncher<Intent> cameraLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_car);

        // Runs when the camera app comes back to us.
        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        Toast.makeText(this, "Photo saved in Pictures/EmergencyApp", Toast.LENGTH_LONG).show();
                    } else if (photoUri != null) {
                        getContentResolver().delete(photoUri, null, null); // user cancelled -> remove empty file
                    }
                });

        findViewById(R.id.btnGas).setOnClickListener(v -> openMapSearch("gas station"));
        findViewById(R.id.btnTow).setOnClickListener(v -> openMapSearch("towing service"));
        findViewById(R.id.btnPhoto).setOnClickListener(v -> takePhoto());
        findViewById(R.id.btnCallRelative).setOnClickListener(v -> callRelative());
        findViewById(R.id.btnShareLocation).setOnClickListener(v -> shareLocation());
        findViewById(R.id.btnBreakdown).setOnClickListener(v -> showBreakdownTips());
    }

    // geo: is understood by Google Maps; "q=" is the search text.
    private void openMapSearch(String query) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(query)));
        startSafely(i);
    }

    private void takePhoto() {
        if (android.os.Build.VERSION.SDK_INT < 29) { // older phones: just open the camera
            startSafely(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA));
            return;
        }

        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, "accident_" + System.currentTimeMillis() + ".jpg");
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
        values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/EmergencyApp");

        photoUri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        if (photoUri == null) {
            Toast.makeText(this, "Could not create photo file", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent camera = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        camera.putExtra(MediaStore.EXTRA_OUTPUT, photoUri); // "save the photo HERE"
        try {
            cameraLauncher.launch(camera);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No camera app found", Toast.LENGTH_SHORT).show();
        }
    }

    private void callRelative() {
        String phone = Profile.get(this, "contactPhone");
        if (phone.isEmpty()) {
            Toast.makeText(this, "No SOS contact saved. Edit your Medical Report.", Toast.LENGTH_LONG).show();
            return;
        }
        startSafely(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone)));
    }

    private void shareLocation() {
        String phone = Profile.get(this, "contactPhone");
        if (phone.isEmpty()) {
            Toast.makeText(this, "No SOS contact saved. Edit your Medical Report.", Toast.LENGTH_LONG).show();
            return;
        }
        Intent sms = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + phone));
        sms.putExtra("sms_body", Profile.buildHelpMessage(this, "My car broke down / I had an accident."));
        startSafely(sms);
    }

    private void showBreakdownTips() {
        new AlertDialog.Builder(this)
                .setTitle("Car breakdown - what to do")
                .setMessage("1. Turn on your hazard lights.\n"
                        + "2. Slowly move the car to the side of the road.\n"
                        + "3. Turn off the engine and pull the handbrake.\n"
                        + "4. Put on a reflective vest if you have one.\n"
                        + "5. Place the warning triangle behind the car.\n"
                        + "6. Get out on the side away from traffic and stand far from the road.\n"
                        + "7. Call roadside assistance or a relative.")
                .setPositiveButton("OK", null)
                .show();
    }

    private void startSafely(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No app found to do this", Toast.LENGTH_SHORT).show();
        }
    }
}
