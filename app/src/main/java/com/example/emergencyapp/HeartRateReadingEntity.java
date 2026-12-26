package com.example.emergencyapp;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/** One row of the database table. */
@Entity(tableName = "heart_rate")
public class HeartRateReadingEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public int bpm;
    public long timestamp;   // from the simulator
    public long receivedAt;  // phone clock, used for "last 24 hours" and cleanup
    public String sourceDevice;
}
