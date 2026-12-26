package com.example.emergencyapp;

import android.content.ActivityNotFoundException;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.IntentCompat;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;

public class CarActivity extends BaseActivity {

    private Uri photoUri;
    private ActivityResultLauncher<Intent> cameraLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_car);
        LocationHelper.warmUp(this);
        if (savedInstanceState != null) {
            photoUri = IntentCompat.getParcelableExtra(
                    new Intent().putExtras(savedInstanceState), "photoUri", Uri.class);
        }

        // Runs when the camera app comes back to us.
        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(), result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        say("Photo saved in Pictures/EmergencyApp");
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
            say("Could not create the photo file");
            return;
        }

        Intent camera = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        camera.putExtra(MediaStore.EXTRA_OUTPUT, photoUri); // "save the photo HERE"
        try {
            cameraLauncher.launch(camera);
        } catch (ActivityNotFoundException e) {
            getContentResolver().delete(photoUri, null, null);
            say("No camera app found");
        }
    }

    private void callRelative() {
        String phone = Profile.get(this, "contactPhone");
        if (phone.isEmpty()) {
            say("No SOS contact saved. Edit your Medical Report.");
            return;
        }
        startSafely(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone)));
    }

    private void shareLocation() {
        String phone = Profile.get(this, "contactPhone");
        if (phone.isEmpty()) {
            say("No SOS contact saved. Edit your Medical Report.");
            return;
        }
        Intent sms = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + phone));
        sms.putExtra("sms_body", Profile.buildHelpMessage(this, "My car broke down / I had an accident."));
        startSafely(sms);
    }

    private void showBreakdownTips() {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        sheet.setContentView(R.layout.sheet_breakdown);
        sheet.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        sheet.show();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putParcelable("photoUri", photoUri);
    }
}
