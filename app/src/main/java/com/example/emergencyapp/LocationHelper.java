package com.example.emergencyapp;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;

import androidx.core.content.ContextCompat;

public class LocationHelper {

    // Returns a Google Maps link like https://maps.google.com/?q=30.04,31.23
    // or null if there is no permission / no location known yet.
    @SuppressLint("MissingPermission")
    public static String getLocationLink(Context c) {
        if (ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return null;
        }

        LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
        Location best = null;

        // Ask every provider (GPS, network...) for its last known position and keep the most accurate.
        for (String provider : lm.getProviders(true)) {
            Location l = lm.getLastKnownLocation(provider);
            if (l != null && (best == null || l.getAccuracy() < best.getAccuracy())) {
                best = l;
            }
        }

        if (best == null) return null;
        return "https://maps.google.com/?q=" + best.getLatitude() + "," + best.getLongitude();
    }
}
