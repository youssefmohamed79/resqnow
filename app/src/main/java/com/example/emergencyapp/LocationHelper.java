package com.example.emergencyapp;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.CancellationSignal;
import android.os.SystemClock;

import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;

public class LocationHelper {

    private static final long SAME_AGE_MS = 2 * 60 * 1000;
    private static final long OLD_MS = 10 * 60 * 1000;

    private static Location current; // newest answer to warmUp()

    public static boolean hasPermission(Context c) {
        return granted(c, Manifest.permission.ACCESS_FINE_LOCATION)
                || granted(c, Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    public static boolean isOn(Context c) {
        return LocationManagerCompat.isLocationEnabled(
                (LocationManager) c.getSystemService(Context.LOCATION_SERVICE));
    }

    public static boolean isPrecise(Context c) {
        return granted(c, Manifest.permission.ACCESS_FINE_LOCATION);
    }

    private static boolean granted(Context c, String p) {
        return ContextCompat.checkSelfPermission(c, p) == PackageManager.PERMISSION_GRANTED;
    }

    /** Asks for a fresh position now, so it is ready when a message is built. Never blocks. */
    @SuppressLint("MissingPermission")
    public static void warmUp(Context c) {
        if (!hasPermission(c)) return;
        LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
        for (String provider : lm.getProviders(true)) {
            try {
                LocationManagerCompat.getCurrentLocation(lm, provider, (CancellationSignal) null,
                        ContextCompat.getMainExecutor(c), l -> {
                            if (l != null) current = better(current, l);
                        });
            } catch (SecurityException ignored) { // GPS needs "precise"; coarse-only still has others
            }
        }
    }

    // Newer wins; when both are about the same age, the more accurate one wins.
    private static Location better(Location a, Location b) {
        if (a == null) return b;
        if (b == null) return a;
        long newerBy = (b.getElapsedRealtimeNanos() - a.getElapsedRealtimeNanos()) / 1_000_000;
        if (Math.abs(newerBy) > SAME_AGE_MS) return newerBy > 0 ? b : a;
        return b.getAccuracy() < a.getAccuracy() ? b : a;
    }

    // Returns a Google Maps link like https://maps.google.com/?q=30.04,31.23
    // or null if there is no permission / no location known yet.
    @SuppressLint("MissingPermission")
    public static String getLocationLink(Context c) {
        if (!hasPermission(c)) return null;

        LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
        Location best = current;
        for (String provider : lm.getProviders(true)) {
            try {
                best = better(best, lm.getLastKnownLocation(provider));
            } catch (SecurityException ignored) {
            }
        }
        if (best == null) return null;

        String link = "https://maps.google.com/?q=" + best.getLatitude() + "," + best.getLongitude();
        long age = (SystemClock.elapsedRealtimeNanos() - best.getElapsedRealtimeNanos()) / 1_000_000;
        if (!granted(c, Manifest.permission.ACCESS_FINE_LOCATION)) link += " (approximate)";
        return age > OLD_MS ? link + " (last known, " + age / 60000 + " min old)" : link;
    }
}
