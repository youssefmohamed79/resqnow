package com.example.emergencyapp;

import org.json.JSONException;
import org.json.JSONObject;

/** Turns ONE line of text into a reading, or null if anything is wrong. */
public final class HeartRateParser {

    private HeartRateParser() {
    }

    public static HeartRateReading parse(String line, String source) {
        try {
            JSONObject json = new JSONObject(line.trim());
            if (!"HEART_RATE".equals(json.opt("type"))) return null;

            Object bpm = json.opt("bpm");
            Object time = json.opt("timestamp");
            // Must be whole numbers: rejects "80" (text) and 80.5 (decimal).
            if (!isWholeNumber(bpm) || !isWholeNumber(time)) return null;

            long bpmValue = ((Number) bpm).longValue();
            long timeValue = ((Number) time).longValue();
            if (bpmValue < 40 || bpmValue > 200 || timeValue <= 0) return null;

            return new HeartRateReading((int) bpmValue, timeValue, source);
        } catch (JSONException e) {
            return null;
        }
    }

    private static boolean isWholeNumber(Object value) {
        return value instanceof Integer || value instanceof Long;
    }
}
