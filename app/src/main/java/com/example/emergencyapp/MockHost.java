package com.example.emergencyapp;

/** What a mock input needs from the heart-rate screen (all called on the main thread). */
public interface MockHost {
    void onMockConnection(boolean connected);

    void onReading(HeartRateReading reading); // the SAME method real Bluetooth uses
}
