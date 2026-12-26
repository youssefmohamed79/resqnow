package com.example.emergencyapp;

/** Pure rules, kept free of Android classes so unit tests can run them. */
public final class SosRules {

    private SosRules() {
    }

    public static boolean isAbnormalHeartRate(int bpm) {
        return bpm < 60 || bpm > 120;
    }

    /** 3 to 15 digits, optional leading +; spaces, dashes and brackets are ignored. */
    public static boolean isValidPhone(String phone) {
        return phone.replaceAll("[\\s()\\-]", "").matches("\\+?\\d{3,15}");
    }
}
