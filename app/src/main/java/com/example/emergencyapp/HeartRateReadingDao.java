package com.example.emergencyapp;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

/** The SQL questions we can ask the database. */
@Dao
public interface HeartRateReadingDao {

    @Insert
    void insert(HeartRateReadingEntity reading);

    @Query("SELECT * FROM heart_rate ORDER BY timestamp DESC LIMIT 1")
    HeartRateReadingEntity latest();

    @Query("SELECT * FROM heart_rate ORDER BY timestamp DESC LIMIT :limit")
    List<HeartRateReadingEntity> recent(int limit);

    @Query("SELECT * FROM heart_rate WHERE receivedAt >= :since ORDER BY timestamp DESC")
    List<HeartRateReadingEntity> receivedSince(long since);

    @Query("DELETE FROM heart_rate WHERE receivedAt < :before")
    int deleteOlderThan(long before);
}
