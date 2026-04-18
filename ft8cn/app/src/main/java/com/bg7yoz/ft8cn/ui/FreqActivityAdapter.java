package com.bg7yoz.ft8cn.ui;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bg7yoz.ft8cn.R;

import java.util.ArrayList;

public class FreqActivityAdapter extends RecyclerView.Adapter<FreqActivityAdapter.FreqHolder> {

    public static class FreqEntry {
        public final int freqHz;
        public final int count;

        public FreqEntry(int freqHz, int count) {
            this.freqHz = freqHz;
            this.count = count;
        }
    }

    private final ArrayList<FreqEntry> entries;

    public FreqActivityAdapter(ArrayList<FreqEntry> entries) {
        this.entries = entries;
    }

    @NonNull
    @Override
    public FreqHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.freq_activity_item, parent, false);
        return new FreqHolder(view);
    }

    @SuppressLint("DefaultLocale")
    @Override
    public void onBindViewHolder(@NonNull FreqHolder holder, int position) {
        FreqEntry entry = entries.get(position);
        holder.hzView.setText(String.format("%d Hz", entry.freqHz));
        holder.countView.setText(String.format("%d msgs", entry.count));
    }

    @Override
    public int getItemCount() {
        return entries.size();
    }

    static class FreqHolder extends RecyclerView.ViewHolder {
        TextView hzView;
        TextView countView;

        FreqHolder(@NonNull View itemView) {
            super(itemView);
            hzView = itemView.findViewById(R.id.freqActivityHzTextView);
            countView = itemView.findViewById(R.id.freqActivityCountTextView);
        }
    }
}
