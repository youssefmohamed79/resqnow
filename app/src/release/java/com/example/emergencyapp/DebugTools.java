package com.example.emergencyapp;

import android.app.Activity;
import android.view.ViewGroup;

/** RELEASE version: no mock receiver, no buttons, nothing runs. */
final class DebugTools {

    private DebugTools() {
    }

    static Runnable attach(Activity activity, ViewGroup container, MockHost host) {
        return () -> { };
    }
}
