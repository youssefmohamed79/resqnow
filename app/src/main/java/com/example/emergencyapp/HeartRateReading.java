package com.example.emergencyapp;

import java.text.DateFormat;
import java.util.Date;

/** One heart-rate reading (plain model used by the UI). */
public class HeartRateReading {
    public final int bpm;
    public final long timestamp;      // sent by the simulator (milliseconds)
    public final String sourceDevice; // simulator's Bluetooth name or address

    public HeartRateReading(int bpm, long timestamp, String sourceDevice) {
        this.bpm = bpm;
        this.timestamp = timestamp;
        this.sourceDevice = sourceDevice;
    }

    public String formattedTime() {
        return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.MEDIUM)
                .format(new Date(timestamp));
    }

    public static String category(int bpm) {
        if (bpm < 60) return "Low — demonstration status only";
        if (bpm <= 120) return "Normal — demonstration status only";
        return "High — demonstration status only";
    }
}
