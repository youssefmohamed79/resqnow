package com.example.emergencyapp;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.telephony.SmsManager;
import android.util.Log;

import androidx.core.content.ContextCompat;

import java.util.ArrayList;

/** Automatic SOS: send the SMS AND call the SOS contact, with no countdown. */
public final class SosHelper {

    private SosHelper() {
    }

    @SuppressWarnings("deprecation") // getDefault() is needed on Android 11 and older
    @SuppressLint("MissingPermission")
    public static String sosNow(Activity activity, String reason) {
        String phone = Profile.get(activity, "contactPhone");
        if (phone.isEmpty()) return "SOS failed: no SOS contact in your Medical Report";

        String result;
        if (granted(activity, Manifest.permission.SEND_SMS)) {
            try {
                SmsManager sms = Build.VERSION.SDK_INT >= 31
                        ? activity.getSystemService(SmsManager.class) : SmsManager.getDefault();
                ArrayList<String> parts =
                        sms.divideMessage(Profile.buildHelpMessage(activity, reason));
                sms.sendMultipartTextMessage(phone, null, parts, null, null);
                result = "SOS SMS sent";
            } catch (Exception e) {
                Log.e("ResQNow-SOS", "SMS failed", e);
                result = "SOS SMS failed";
            }
        } else {
            result = "No SMS permission";
        }

        // ACTION_CALL dials by itself; without the permission we can only open the dialer.
        String action = granted(activity, Manifest.permission.CALL_PHONE)
                ? Intent.ACTION_CALL : Intent.ACTION_DIAL;
        try {
            activity.startActivity(new Intent(action, Uri.parse("tel:" + Uri.encode(phone))));
        } catch (ActivityNotFoundException | SecurityException e) {
            result += ", call could not start";
        }
        return result;
    }

    private static boolean granted(Activity activity, String permission) {
        return ContextCompat.checkSelfPermission(activity, permission)
                == PackageManager.PERMISSION_GRANTED;
    }
}
