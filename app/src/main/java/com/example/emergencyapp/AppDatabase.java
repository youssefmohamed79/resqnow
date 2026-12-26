package com.example.emergencyapp;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {HeartRateReadingEntity.class}, version = 1, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    public abstract HeartRateReadingDao heartRateDao();

    private static volatile AppDatabase instance;

    // Only ONE database object for the whole app.
    public static AppDatabase get(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(context.getApplicationContext(),
                            AppDatabase.class, "resqnow.db").build();
                }
            }
        }
        return instance;
    }
}
