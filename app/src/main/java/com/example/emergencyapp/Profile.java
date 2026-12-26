package com.example.emergencyapp;

import android.content.Context;
import android.content.SharedPreferences;

// Saves and reads the Medical ID. SharedPreferences = a tiny key-value notebook stored on the phone.
public class Profile {

    private static final String PREFS = "medical_id";

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean isSaved(Context c) {
        return prefs(c).getBoolean("saved", false);
    }

    public static String get(Context c, String key) {
        return prefs(c).getString(key, "");
    }

    public static void save(Context c, String name, String blood, String allergies,
                            String conditions, String notes, String contactName, String contactPhone) {
        prefs(c).edit()
                .putBoolean("saved", true)
                .putString("name", name)
                .putString("blood", blood)
                .putString("allergies", allergies)
                .putString("conditions", conditions)
                .putString("notes", notes)
                .putString("contactName", contactName)
                .putString("contactPhone", contactPhone)
                .apply();
    }

    // The help message used by every SMS in the app.
    public static String buildHelpMessage(Context c, String situation) {
        String link = LocationHelper.getLocationLink(c);
        String where = (link != null) ? "My location: " + link : "My location is unavailable.";
        StringBuilder message = new StringBuilder("EMERGENCY! ").append(situation);
        for (String[] field : new String[][]{{"Name", "name"}, {"Blood type", "blood"},
                {"Allergies", "allergies"}, {"Conditions", "conditions"}, {"Notes", "notes"}}) {
            String value = get(c, field[1]);
            if (!value.isEmpty()) message.append(' ').append(field[0]).append(": ").append(value).append('.');
        }
        return message.append(' ').append(where).toString();
    }
}
