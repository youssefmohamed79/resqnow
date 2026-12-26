package com.example.emergencyapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class HeartRateAdapter extends RecyclerView.Adapter<HeartRateAdapter.Row> {

    private final List<HeartRateReading> items = new ArrayList<>();

    static class Row extends RecyclerView.ViewHolder {
        final TextView bpm, time;

        Row(View view) {
            super(view);
            bpm = view.findViewById(R.id.tvRowBpm);
            time = view.findViewById(R.id.tvRowTime);
        }
    }

    public void setItems(List<HeartRateReading> readings) {
        items.clear();
        items.addAll(readings);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Row onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Row(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_heart_rate, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Row row, int position) {
        HeartRateReading r = items.get(position);
        row.bpm.setText(r.bpm + " BPM");
        row.time.setText(r.formattedTime());
    }

    @Override
    public int getItemCount() {
        return items.size();
    }
}
