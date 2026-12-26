package com.example.emergencyapp;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** All database work happens here, on a background thread. */
public class HeartRateRepository {

    public interface Callback {
        void onLoaded(List<HeartRateReading> recent, HeartRateReading latest, int last24h);
    }

    private static final String TAG = "ResQNow-DB";
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final long DAY_MS = 24L * 60 * 60 * 1000;

    private final Context context;
    private final Handler main = new Handler(Looper.getMainLooper());

    public HeartRateRepository(Context context) {
        this.context = context.getApplicationContext();
    }

    public void save(HeartRateReading reading) {
        EXECUTOR.execute(() -> {
            try {
                HeartRateReadingEntity row = new HeartRateReadingEntity();
                row.bpm = reading.bpm;
                row.timestamp = reading.timestamp;
                row.receivedAt = System.currentTimeMillis();
                row.sourceDevice = reading.sourceDevice;
                AppDatabase.get(context).heartRateDao().insert(row);
            } catch (RuntimeException e) {
                Log.e(TAG, "Could not save reading", e);
            }
        });
    }

    public void load(Callback callback) {
        EXECUTOR.execute(() -> {
            try {
                HeartRateReadingDao dao = AppDatabase.get(context).heartRateDao();
                List<HeartRateReading> recent = new ArrayList<>();
                for (HeartRateReadingEntity row : dao.recent(30)) recent.add(toModel(row));
                HeartRateReadingEntity last = dao.latest();
                HeartRateReading latest = (last == null) ? null : toModel(last);
                int count = dao.receivedSince(System.currentTimeMillis() - DAY_MS).size();
                main.post(() -> callback.onLoaded(recent, latest, count));
            } catch (RuntimeException e) {
                Log.e(TAG, "Could not load readings", e);
            }
        });
    }

    public void deleteOlderThanDays(int days) {
        EXECUTOR.execute(() -> {
            try {
                AppDatabase.get(context).heartRateDao()
                        .deleteOlderThan(System.currentTimeMillis() - days * DAY_MS);
            } catch (RuntimeException e) {
                Log.e(TAG, "Could not delete old readings", e);
            }
        });
    }

    private static HeartRateReading toModel(HeartRateReadingEntity row) {
        return new HeartRateReading(row.bpm, row.timestamp, row.sourceDevice);
    }
}
