package com.example.emergencyapp;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.PendingIntent;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.telephony.SmsManager;
import android.util.Log;

import androidx.core.content.ContextCompat;

import java.util.ArrayList;

/** The one place that sends the SOS SMS (countdown screen and automatic heart-rate alert). */
public final class SosHelper {

    public interface Result {   // called once, on the main thread
        void done(boolean sent, String message);
    }

    private static final long CONFIRM_TIMEOUT_MS = 30_000;

    private SosHelper() {
    }

    /** Sends the help SMS and reports what the phone's radio actually did with it. */
    @SuppressWarnings("deprecation") // getDefault() is needed on Android 11 and older
    public static void sendSms(Context context, String reason, Result result) {
        Context c = context.getApplicationContext();
        String phone = Profile.get(c, "contactPhone");
        if (phone.isEmpty()) {
            result.done(false, "No SOS contact saved. Add one in your Medical Report.");
            return;
        }
        if (!granted(c, Manifest.permission.SEND_SMS)) {
            result.done(false, "SMS permission is off. Allow it in the phone settings.");
            return;
        }
        String contact = Profile.get(c, "contactName");
        String who = contact.isEmpty() ? phone : contact;
        try {
            SmsManager sms = Build.VERSION.SDK_INT >= 31
                    ? c.getSystemService(SmsManager.class) : SmsManager.getDefault();
            ArrayList<String> parts = sms.divideMessage(Profile.buildHelpMessage(c, reason));

            String action = c.getPackageName() + ".SMS_SENT." + System.nanoTime();
            Handler main = new Handler(Looper.getMainLooper());
            int[] waiting = {parts.size()};
            BroadcastReceiver receiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    if (waiting[0] <= 0) return;
                    boolean ok = getResultCode() == Activity.RESULT_OK;
                    waiting[0] = ok ? waiting[0] - 1 : 0;
                    if (waiting[0] > 0) return;
                    main.removeCallbacksAndMessages(null);
                    c.unregisterReceiver(this);
                    result.done(ok, ok ? "SOS message sent to " + who
                            : "The SMS was not sent. Check signal and SIM, then call for help.");
                }
            };
            ContextCompat.registerReceiver(c, receiver, new IntentFilter(action),
                    ContextCompat.RECEIVER_NOT_EXPORTED);

            ArrayList<PendingIntent> sent = new ArrayList<>();
            for (int i = 0; i < parts.size(); i++) {
                sent.add(PendingIntent.getBroadcast(c, i, new Intent(action).setPackage(c.getPackageName()),
                        PendingIntent.FLAG_IMMUTABLE));
            }
            sms.sendMultipartTextMessage(phone, null, parts, sent, null);
            main.postDelayed(() -> {
                if (waiting[0] <= 0) return;
                waiting[0] = 0;
                c.unregisterReceiver(receiver);
                result.done(false, "No confirmation that the SMS was sent. Call for help.");
            }, CONFIRM_TIMEOUT_MS);
        } catch (Exception e) {
            Log.e("ResQNow-SOS", "SMS failed", e);
            result.done(false, "The SMS could not be sent. Call for help.");
        }
    }

    /** Calls directly when allowed; otherwise opens the dialer. Returns false if neither worked. */
    @SuppressLint("MissingPermission")
    public static boolean call(Activity activity, String phone) {
        String action = granted(activity, Manifest.permission.CALL_PHONE)
                ? Intent.ACTION_CALL : Intent.ACTION_DIAL;
        try {
            activity.startActivity(new Intent(action, Uri.parse("tel:" + Uri.encode(phone))));
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }

    private static boolean granted(Context c, String permission) {
        return ContextCompat.checkSelfPermission(c, permission) == PackageManager.PERMISSION_GRANTED;
    }
}
